/*******************************************************************************
 * Copyright 2020 SAP
 * 
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License.  You may obtain a copy
 * of the License at
 * 
 *   http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.  See the
 * License for the specific language governing permissions and limitations under
 * the License.
 ******************************************************************************/
package com.hybris.yps.hyeclipse.extensionmods;

import java.io.File;
import java.io.IOException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.JavaCore;
import org.w3c.dom.Attr;
import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

import com.hybris.hyeclipse.commons.Constants;
import com.hybris.hyeclipse.commons.HybrisUtil;
import com.hybris.yps.hyeclipse.Activator;
import com.hybris.yps.hyeclipse.ExtensionHolder;
import com.hybris.yps.hyeclipse.utils.FixProjectsUtils;
import com.hybris.yps.hyeclipse.wizards.Messages;

public class ExtensionModuleTrimmer {
	
	private ExtensionModuleTrimmer() {
	}
	
	/**
	 * Disables the core and/or web module of an extension after the user deselected it.
	 * <p>
	 * A module is only trimmed when {@code extensioninfo.xml} still declares it: its
	 * declaration is commented out and its sources are deleted. Modules that are not
	 * declared are left untouched, so no files are deleted for them.
	 *
	 * @param monitor   progress monitor
	 * @param extension extension holding the requested module selection
	 */
	public static void configureExtension(IProgressMonitor monitor, final ExtensionHolder extension) {
		monitor.beginTask(Messages.ExtensionModuleTrimmer_removing, 10);
		String extensionPath = extension.getPath();

		if (HybrisUtil.isHybrisModuleRoot(new File(extensionPath))) {
			try {
				IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(extension.getName());
				DocumentBuilderFactory docFactory = DocumentBuilderFactory.newInstance();
				docFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
				docFactory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
				DocumentBuilder docBuilder = docFactory.newDocumentBuilder();

				File extInfo = new File(extensionPath, Constants.EXTENSION_INFO_XML);
				Document doc = docBuilder.parse(extInfo);
				boolean updateProject = false;
				if (!extension.isCoreModule() && removeAndAddComment(doc, "coremodule")) {
					removeSourceFolder(monitor, project, "src", "src");
					removeSourceFolder(monitor, project, "gensrc", "gensrc");
					project.getFile("resources/" + extension.getName() + "-spring.xml").delete(true, false, monitor);
					project.getFile("resources/" + extension.getName() + "-items.xml").delete(true, false, monitor);
					updateProject = true;
				}
				if (!extension.isWebModule() && removeAndAddComment(doc, "webmodule")) {
					removeSourceFolder(monitor, project, "web", "web/src");
					updateProject = true;
				}
				if (updateProject) {
					TransformerFactory transformerFactory = TransformerFactory.newInstance();
					transformerFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
					transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
					transformerFactory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
					Transformer transformer = transformerFactory.newTransformer();
					transformer.transform(new DOMSource(doc), new StreamResult(extInfo));
					monitor.worked(5);

					project.refreshLocal(IResource.DEPTH_INFINITE, monitor);
				}
			} catch (ParserConfigurationException | SAXException | IOException | CoreException | TransformerException e) {
				Activator.logError("Could not configure modules of extension " + extension.getName(), e);
			}

		}
		monitor.worked(5);
		monitor.done();
	}

	private static void removeSourceFolder(IProgressMonitor monitor, IProject project, String folderName,
			String classpathEntry) throws CoreException {
		IFolder webFolder = project.getFolder(folderName);
		if (webFolder != null) {
			webFolder.delete(true, false, monitor);
		}
		// Project is missing required source folder: 'web/src'
		IJavaProject javaProject = JavaCore.create(project);
		if (javaProject.isOnClasspath(project.getFolder(classpathEntry))) {
			FixProjectsUtils.removeFromClassPath(project.getFolder(classpathEntry), javaProject, monitor);
		}
	}

	/**
	 * Comments out the module declaration.
	 *
	 * @return {@code true} if the module was declared and has been commented out
	 */
	private static boolean removeAndAddComment(Document doc, String moduleName) {
		Node moduleNode = doc.getElementsByTagName(moduleName).item(0);
		if (moduleNode == null) {
			return false;
		}
		Node extensionNode = moduleNode.getParentNode();
		NamedNodeMap attrs = moduleNode.getAttributes();
		StringBuilder sb = new StringBuilder("<");
		sb.append(moduleName);
		for (int i = 0; i < attrs.getLength(); i++) {
			Attr attribute = (Attr) attrs.item(i);
			sb.append(" " + attribute.getName() + "=\"" + attribute.getValue() + "\"");
		}
		sb.append("/>");

		appendXmlFragment(extensionNode, sb.toString());
		extensionNode.removeChild(moduleNode);
		return true;
	}

	private static void appendXmlFragment(Node parent, String fragment) {
		Document doc = parent.getOwnerDocument();
		Comment comment = doc.createComment(fragment);
		parent.appendChild(comment);
	}

}
