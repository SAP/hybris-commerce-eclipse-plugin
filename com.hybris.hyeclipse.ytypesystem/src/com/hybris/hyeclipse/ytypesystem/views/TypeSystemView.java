/*******************************************************************************
 * Copyright 2020 SAP
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy
 * of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 ******************************************************************************/
package com.hybris.hyeclipse.ytypesystem.views;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.resource.ImageRegistry;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.viewers.IOpenListener;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.OpenEvent;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.part.ViewPart;
import org.eclipse.ui.texteditor.ITextEditor;

import com.hybris.hyeclipse.commons.config.SystemConfig;
import com.hybris.hyeclipse.commons.typesystem.TypeSystemSnapshot;
import com.hybris.hyeclipse.commons.typesystem.YAttributeDescriptor;
import com.hybris.hyeclipse.commons.typesystem.YType;
import com.hybris.hyeclipse.ytypesystem.Activator;
import com.hybris.hyeclipse.ytypesystem.ItemsXmlLocation;
import com.hybris.hyeclipse.ytypesystem.ItemsXmlLocator;

/**
 * Eclipse view displaying Commerce types and their attributes in a navigable tree.
 */
public class TypeSystemView extends ViewPart {

	public static final String ID = "com.hybris.hyeclipse.ytypesystem.views.TypeSystemView"; //$NON-NLS-1$

	private static final Object[] EMPTY_ARRAY = new Object[0];

	private final ItemsXmlLocator locator = new ItemsXmlLocator();
	private Text filterText;
	private TreeViewer treeViewer;
	private Action refreshAction;
	private Action collapseAllAction;
	private Action openDefinitionAction;
	private Action openJavaClassAction;
	private String currentFilter = ""; //$NON-NLS-1$

	@Override
	public void createPartControl(final Composite parent) {
		final Composite container = new Composite(parent, SWT.NONE);
		final GridLayout layout = new GridLayout(1, false);
		layout.marginWidth = 0;
		layout.marginHeight = 0;
		container.setLayout(layout);

		filterText = new Text(container, SWT.SEARCH | SWT.ICON_SEARCH | SWT.ICON_CANCEL);
		filterText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		filterText.setMessage(TypeSystemMessages.TypeSystemView_filterPlaceholder);
		filterText.addModifyListener(new ModifyListener() {
			@Override
			public void modifyText(final ModifyEvent event) {
				currentFilter = filterText.getText().trim().toLowerCase(Locale.ENGLISH);
				treeViewer.refresh();
			}
		});

		treeViewer = new TreeViewer(container, SWT.MULTI | SWT.H_SCROLL | SWT.V_SCROLL | SWT.BORDER);
		treeViewer.getControl().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		treeViewer.setContentProvider(new TypeSystemContentProvider());
		treeViewer.setLabelProvider(new TypeSystemLabelProvider());
		treeViewer.addFilter(new TypeSystemFilter());
		treeViewer.setUseHashlookup(true);
		treeViewer.addOpenListener(new IOpenListener() {
			@Override
			public void open(final OpenEvent event) {
				navigateToSelection(event.getSelection());
			}
		});

		createActions();
		contributeToToolBar();
		hookContextMenu();
		refreshSnapshot();
	}

	@Override
	public void setFocus() {
		if (filterText != null && !filterText.isDisposed()) {
			filterText.setFocus();
		} else if (treeViewer != null && !treeViewer.getControl().isDisposed()) {
			treeViewer.getControl().setFocus();
		}
	}

	private void createActions() {
		final ISharedImages sharedImages = PlatformUI.getWorkbench().getSharedImages();
		refreshAction = new Action(TypeSystemMessages.TypeSystemView_refreshAction) {
			@Override
			public void run() {
				refreshSnapshot();
			}
		};
		refreshAction.setImageDescriptor(sharedImages.getImageDescriptor(ISharedImages.IMG_ELCL_SYNCED));

		collapseAllAction = new Action(TypeSystemMessages.TypeSystemView_collapseAllAction) {
			@Override
			public void run() {
				treeViewer.collapseAll();
			}
		};
		collapseAllAction.setImageDescriptor(sharedImages.getImageDescriptor(ISharedImages.IMG_ELCL_COLLAPSEALL));

		openDefinitionAction = new Action(TypeSystemMessages.TypeSystemView_openDefinitionAction) {
			@Override
			public void run() {
				navigateToSelection(treeViewer.getSelection());
			}
		};

		openJavaClassAction = new Action(TypeSystemMessages.TypeSystemView_openJavaClassAction) {
			@Override
			public void run() {
				openJavaSource(treeViewer.getSelection());
			}
		};
	}

	private void contributeToToolBar() {
		final IToolBarManager toolBar = getViewSite().getActionBars().getToolBarManager();
		toolBar.add(refreshAction);
		toolBar.add(collapseAllAction);
	}

	private void hookContextMenu() {
		final MenuManager menuManager = new MenuManager("#PopupMenu"); //$NON-NLS-1$
		menuManager.setRemoveAllWhenShown(true);
		menuManager.addMenuListener(new IMenuListener() {
			@Override
			public void menuAboutToShow(final IMenuManager manager) {
				if (!treeViewer.getSelection().isEmpty()) {
					manager.add(openJavaClassAction);
					manager.add(openDefinitionAction);
				}
			}
		});
		final Menu menu = menuManager.createContextMenu(treeViewer.getControl());
		treeViewer.getControl().setMenu(menu);
		getSite().registerContextMenu(menuManager, treeViewer);
	}

	private void refreshSnapshot() {
		final Activator plugin = Activator.getDefault();
		final TypeSystemSnapshot snapshot = plugin != null ? plugin.getTypeSystemSnapshot()
				: TypeSystemSnapshot.empty();
		treeViewer.setInput(snapshot);
		setStatusMessage(null);
	}

	private void navigateToSelection(final ISelection selection) {
		if (!(selection instanceof IStructuredSelection)) {
			return;
		}
		final Object element = ((IStructuredSelection) selection).getFirstElement();
		if (element == null) {
			return;
		}
		final TypeSystemSnapshot snapshot = (TypeSystemSnapshot) treeViewer.getInput();
		final String label;
		if (element instanceof YType) {
			label = ((YType) element).getCode();
		} else if (element instanceof AttributeNode) {
			final AttributeNode node = (AttributeNode) element;
			label = node.ownerType.getCode() + "." + node.descriptor.getQualifier(); //$NON-NLS-1$
		} else {
			return;
		}

		final Job job = new Job(TypeSystemMessages.TypeSystemView_locateJobTitle) {
			@Override
			protected IStatus run(final IProgressMonitor monitor) {
				final SystemConfig config;
				try {
					config = Activator.getDefault().getSystemConfig();
				} catch (IllegalStateException e) {
					asyncStatus(TypeSystemMessages.TypeSystemView_platformUnavailable);
					return Status.OK_STATUS;
				}
				final List<File> itemsFiles = ItemsXmlLocator.collectItemsFiles(config);
				final Optional<ItemsXmlLocation> location;
				if (element instanceof YType) {
					location = locator.findType(((YType) element).getCode(), itemsFiles, monitor);
				} else {
					final AttributeNode node = (AttributeNode) element;
					location = locator.findAttribute(node.ownerType, node.descriptor, snapshot, itemsFiles, monitor);
				}
				if (monitor.isCanceled()) {
					return Status.CANCEL_STATUS;
				}
				if (location.isPresent()) {
					asyncOpen(location.get());
				} else {
					asyncStatus(NLS.bind(TypeSystemMessages.TypeSystemView_definitionNotFound, label));
				}
				return Status.OK_STATUS;
			}
		};
		job.setUser(true);
		job.schedule();
	}

	private void openJavaSource(final ISelection selection) {
		if (!(selection instanceof IStructuredSelection)) {
			return;
		}
		final Object element = ((IStructuredSelection) selection).getFirstElement();
		if (element == null) {
			return;
		}

		final String sourcePath;
		final int sourceLine;
		final String className;
		if (element instanceof YType) {
			final YType type = (YType) element;
			sourcePath = type.getSourcePath();
			sourceLine = type.getSourceLine();
			className = type.getJavaClassName();
		} else if (element instanceof AttributeNode) {
			final YAttributeDescriptor descriptor = ((AttributeNode) element).descriptor;
			sourcePath = descriptor.getSourcePath();
			sourceLine = descriptor.getSourceLine();
			className = descriptor.getDeclaringClass();
		} else {
			return;
		}

		if (sourcePath == null || sourcePath.isEmpty()) {
			setStatusMessage(NLS.bind(TypeSystemMessages.TypeSystemView_javaSourceNotFound, className));
			return;
		}
		final IPath path;
		try {
			path = Path.fromPortableString(sourcePath);
		} catch (IllegalArgumentException e) {
			setStatusMessage(NLS.bind(TypeSystemMessages.TypeSystemView_javaSourceNotFound, className));
			return;
		}
		if (!path.isAbsolute() || path.segmentCount() == 0) {
			setStatusMessage(NLS.bind(TypeSystemMessages.TypeSystemView_javaSourceNotFound, className));
			return;
		}
		final IFile javaFile = ResourcesPlugin.getWorkspace().getRoot().getFile(path);
		if (!javaFile.isAccessible()) {
			setStatusMessage(NLS.bind(TypeSystemMessages.TypeSystemView_javaSourceNotFound, className));
			return;
		}

		try {
			final IEditorPart editor = IDE.openEditor(getSite().getPage(), javaFile);
			if (editor instanceof ITextEditor) {
				final ITextEditor textEditor = (ITextEditor) editor;
				final IDocument document = textEditor.getDocumentProvider().getDocument(textEditor.getEditorInput());
				if (document != null && sourceLine > 0 && sourceLine <= document.getNumberOfLines()) {
					final IRegion region = document.getLineInformation(sourceLine - 1);
					textEditor.selectAndReveal(region.getOffset(), region.getLength());
				}
			}
			setStatusMessage(null);
		} catch (CoreException | BadLocationException e) {
			Activator.logError(TypeSystemMessages.TypeSystemView_openJavaSourceError, e);
			setStatusMessage(TypeSystemMessages.TypeSystemView_openJavaSourceError);
		}
	}

	private void asyncStatus(final String message) {
		if (treeViewer == null || treeViewer.getControl().isDisposed()) {
			return;
		}
		treeViewer.getControl().getDisplay().asyncExec(new Runnable() {
			@Override
			public void run() {
				if (!treeViewer.getControl().isDisposed()) {
					setStatusMessage(message);
				}
			}
		});
	}

	private void asyncOpen(final ItemsXmlLocation location) {
		if (treeViewer == null || treeViewer.getControl().isDisposed()) {
			return;
		}
		treeViewer.getControl().getDisplay().asyncExec(new Runnable() {
			@Override
			public void run() {
				if (!treeViewer.getControl().isDisposed()) {
					setStatusMessage(null);
					openLocation(location);
				}
			}
		});
	}

	private void setStatusMessage(final String message) {
		if (getViewSite() != null && getViewSite().getActionBars() != null
				&& getViewSite().getActionBars().getStatusLineManager() != null) {
			getViewSite().getActionBars().getStatusLineManager().setMessage(message);
		}
	}

	private void openLocation(final ItemsXmlLocation location) {
		final IWorkbenchPage page = getSite().getPage();
		final File file = location.getFile();
		final IFile[] matches = ResourcesPlugin.getWorkspace().getRoot().findFilesForLocationURI(file.toURI());
		final IFile workspaceFile = matches.length > 0 ? matches[0] : null;
		try {
			if (workspaceFile != null && workspaceFile.exists()) {
				final IMarker marker = workspaceFile.createMarker(IMarker.TEXT);
				try {
					marker.setAttribute(IMarker.LINE_NUMBER, location.getLine());
					IDE.openEditor(page, marker);
				} finally {
					marker.delete();
				}
			} else if (file.isFile()) {
				final IEditorPart opened = IDE.openEditorOnFileStore(page,
						EFS.getLocalFileSystem().getStore(file.toURI()));
				if (opened instanceof ITextEditor) {
					final ITextEditor textEditor = (ITextEditor) opened;
					final IDocument document = textEditor.getDocumentProvider().getDocument(textEditor.getEditorInput());
					if (document != null) {
						final IRegion region = document.getLineInformation(Math.max(0, location.getLine() - 1));
						textEditor.selectAndReveal(region.getOffset(), region.getLength());
					}
				}
			}
		} catch (CoreException | BadLocationException e) {
			Activator.logError(TypeSystemMessages.TypeSystemView_openEditorError, e);
		}
	}

	private static String simpleTypeName(final String javaType) {
		if (javaType == null || javaType.isEmpty()) {
			return ""; //$NON-NLS-1$
		}
		final int genericStart = javaType.indexOf('<');
		if (genericStart >= 0) {
			final String outer = simpleTypeName(javaType.substring(0, genericStart));
			final String inner = javaType.substring(genericStart + 1, javaType.length() - (javaType.endsWith(">") ? 1 : 0)); //$NON-NLS-1$
			return outer + "<" + simpleTypeName(inner) + ">"; //$NON-NLS-1$ //$NON-NLS-2$
		}
		final int lastDot = javaType.lastIndexOf('.');
		return lastDot >= 0 ? javaType.substring(lastDot + 1) : javaType;
	}

	private static final class AttributeNode {
		private final YType ownerType;
		private final YAttributeDescriptor descriptor;

		private AttributeNode(final YType ownerType, final YAttributeDescriptor descriptor) {
			this.ownerType = ownerType;
			this.descriptor = descriptor;
		}

		@Override
		public boolean equals(final Object obj) {
			if (this == obj) {
				return true;
			}
			if (!(obj instanceof AttributeNode)) {
				return false;
			}
			final AttributeNode other = (AttributeNode) obj;
			return Objects.equals(ownerType.getCode(), other.ownerType.getCode())
					&& Objects.equals(descriptor.getQualifier(), other.descriptor.getQualifier());
		}

		@Override
		public int hashCode() {
			return Objects.hash(ownerType.getCode(), descriptor.getQualifier());
		}
	}

	private static final class TypeSystemContentProvider implements ITreeContentProvider {

		private static final Comparator<YAttributeDescriptor> BY_QUALIFIER = new Comparator<YAttributeDescriptor>() {
			@Override
			public int compare(final YAttributeDescriptor left, final YAttributeDescriptor right) {
				return left.getQualifier().compareToIgnoreCase(right.getQualifier());
			}
		};

		@Override
		public Object[] getElements(final Object inputElement) {
			if (!(inputElement instanceof TypeSystemSnapshot)) {
				return EMPTY_ARRAY;
			}
			final Collection<YType> types = ((TypeSystemSnapshot) inputElement).getTypes();
			return types.toArray();
		}

		@Override
		public Object[] getChildren(final Object parentElement) {
			if (!(parentElement instanceof YType)) {
				return EMPTY_ARRAY;
			}
			final YType type = (YType) parentElement;
			final List<YAttributeDescriptor> sorted = new ArrayList<>(type.getAttributes());
			sorted.sort(BY_QUALIFIER);
			final Object[] children = new Object[sorted.size()];
			for (int i = 0; i < sorted.size(); i++) {
				children[i] = new AttributeNode(type, sorted.get(i));
			}
			return children;
		}

		@Override
		public Object getParent(final Object element) {
			if (element instanceof AttributeNode) {
				return ((AttributeNode) element).ownerType;
			}
			return null;
		}

		@Override
		public boolean hasChildren(final Object element) {
			return element instanceof YType && !((YType) element).getAttributes().isEmpty();
		}
	}

	private static final class TypeSystemLabelProvider extends LabelProvider {

		private static final String TYPE_IMAGE_KEY = "typeSystem.type"; //$NON-NLS-1$
		private static final String ATTRIBUTE_IMAGE_KEY = "typeSystem.attribute"; //$NON-NLS-1$

		@Override
		public String getText(final Object element) {
			if (element instanceof YType) {
				final YType type = (YType) element;
				Activator.log(String.format("type: %s", type.getCode()));
				return type.getCode();
			}
			if (element instanceof AttributeNode) {
				final YAttributeDescriptor descriptor = ((AttributeNode) element).descriptor;
				Activator.log(String.format("attribute: %s.%s : %s", descriptor.getDeclaringClass(), descriptor.getQualifier(), simpleTypeName(descriptor.getJavaType())));
				return descriptor.getQualifier() + " : " + simpleTypeName(descriptor.getJavaType()); //$NON-NLS-1$
			}
			return super.getText(element);
		}

		@Override
		public Image getImage(final Object element) {
			if (element instanceof YType) {
				return getNodeImage(TYPE_IMAGE_KEY, "icons/type.svg"); //$NON-NLS-1$
			}
			if (element instanceof AttributeNode) {
				return getNodeImage(ATTRIBUTE_IMAGE_KEY, "icons/attribute.svg"); //$NON-NLS-1$
			}
			return super.getImage(element);
		}

		private Image getNodeImage(final String key, final String path) {
			final ImageRegistry imageRegistry = Activator.getDefault().getImageRegistry();
			Image image = imageRegistry.get(key);
			if (image == null) {
				imageRegistry.put(key, Activator.getImageDescriptor(path));
				image = imageRegistry.get(key);
			}
			return image;
		}
	}

	private final class TypeSystemFilter extends ViewerFilter {

		@Override
		public boolean select(final Viewer viewer, final Object parentElement, final Object element) {
			if (currentFilter.isEmpty()) {
				return true;
			}
			if (element instanceof YType) {
				final YType type = (YType) element;
				if (type.getCode().toLowerCase(Locale.ENGLISH).contains(currentFilter)) {
					return true;
				}
				for (final YAttributeDescriptor attr : type.getAttributes()) {
					if (attr.getQualifier().toLowerCase(Locale.ENGLISH).contains(currentFilter)) {
						return true;
					}
				}
				return false;
			}
			if (element instanceof AttributeNode) {
				final AttributeNode node = (AttributeNode) element;
				return node.descriptor.getQualifier().toLowerCase(Locale.ENGLISH).contains(currentFilter)
						|| node.ownerType.getCode().toLowerCase(Locale.ENGLISH).contains(currentFilter);
			}
			return true;
		}
	}
}
