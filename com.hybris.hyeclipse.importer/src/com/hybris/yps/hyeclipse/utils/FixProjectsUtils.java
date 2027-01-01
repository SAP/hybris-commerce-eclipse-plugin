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
package com.hybris.yps.hyeclipse.utils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Set;

import org.eclipse.core.resources.ICommand;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jdt.core.IClasspathEntry;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.JavaModelException;

import com.hybris.hyeclipse.commons.Constants;
import com.hybris.yps.hyeclipse.Activator;
import com.hybris.yps.hyeclipse.ExtensionHolder;

public class FixProjectsUtils {
	private static final String CONFIG_DIR = "config";
	private static Activator plugin = Activator.getDefault();
	private static final boolean DEBUG = plugin.isDebugging();
	
	private FixProjectsUtils() {
		// hiding implicit constructor
	}
	
	public static Set<ExtensionHolder> getAllExtensionsForPlatform() {
		return plugin.getAllExtensionsForPlatform();
	}
	
	public static String getConfigDirectory()
	{
		return plugin.getConfigDirectory();
	}
	
	public static Set<IProject> getProjectsNotInLocalExtensionsFile() {
		Set<ExtensionHolder> exts = getAllExtensionsForPlatform();
		Set<IProject> allHybrisProjects = getAllHybrisProjects();

		Set<IProject> projectsNotInLocalExts = new HashSet<>();
		for (IProject project : allHybrisProjects) {
			boolean found = false;
			for (ExtensionHolder ext : exts) {

				Path projectLocation = Path.of(project.getLocation().toFile().getAbsolutePath());
				Path extLocation = Path.of(ext.getPath());
				try {
					if (Files.isSameFile(projectLocation, extLocation)
							|| (project.getName().equals(Constants.PLATFROM) || (project.getName().equals(CONFIG_DIR)))) {
						found = true;
						break;
					}
				} catch (IOException e) {
					throw new IllegalStateException(e);
				}
			}
			// if we get here there is no path
			if (!found && (!project.getName().equals(Constants.PLATFROM) && !project.getName().equals(CONFIG_DIR))) {
				projectsNotInLocalExts.add(project);
			}
		}
		return projectsNotInLocalExts;
	}
		
	public static Set<ExtensionHolder> getExtensionsNotInWorkspace(String platformHome) {

		Set<ExtensionHolder> exts = getAllExtensionsForPlatform();

		// add platform and config to the list of extensions
		ExtensionHolder platformHolder = new ExtensionHolder(platformHome, Constants.PLATFROM);
		exts.add(platformHolder);
		ExtensionHolder configHolder = new ExtensionHolder(getConfigDirectory(), CONFIG_DIR);
		exts.add(configHolder);

		Set<IProject> allHybrisProjects = getAllHybrisProjects();

		Set<ExtensionHolder> extensionsNotInWorkspace = new HashSet<>();
		for (ExtensionHolder ext : exts) {

			boolean found = false;
			for (IProject project : allHybrisProjects) {
				Path projectLocation = Path.of(project.getLocation().toFile().getAbsolutePath());
				Path extLocation = Path.of(ext.getPath());
				try {
					if (Files.isSameFile(projectLocation, extLocation)) {
						// Match in workspace and localextensions.xml: between extension & project
						found = true;
						break;
					}
				} catch (IOException e) {
					throw new IllegalStateException(e);
				}
			}
			// if we get here there is no match
			if (!found) {
				if (DEBUG)
					Activator.log(
							"No match in workspace for extension [" + ext.getName() + "] path [" + ext.getPath() + "]");
				extensionsNotInWorkspace.add(ext);
			}
		}

		return extensionsNotInWorkspace;
	}
	
	/**
	 * We don't want to touch any projects that are not hybris extensions so we do some filtering
	 * @return
	 */
	public static Set<IProject> getAllHybrisProjects()
	{
		final Set<IProject> filteredProjects = new HashSet<>();
		final IProject[] projects = ResourcesPlugin.getWorkspace().getRoot().getProjects();
		for (IProject project : projects)
		{
			if (isAHybrisExtension(project))
			{
				if (DEBUG)
					Activator.log("hybris project found [" +  project.getName() + "]");
				filteredProjects.add(project);
			}
		}
		return filteredProjects;
	}
	
	public static Set<IProject> getAllOpenHybrisProjects()
	{
		final Set<IProject> filteredProjects = new HashSet<>();
		final IProject[] projects = ResourcesPlugin.getWorkspace().getRoot().getProjects();
		for (IProject project : projects)
		{
			if (isAHybrisExtension(project) && project.isOpen())
			{
				if (DEBUG)
					Activator.log("hybris project found [" +  project.getName() + "]");
				filteredProjects.add(project);
			}
		}
		return filteredProjects;
	}
	
	/**
	 * Return true if there is an extensioninfo.xml file in the root of the project directory
	 * @param project
	 * @return
	 */
	public static boolean isAHybrisExtension(IProject project) {
		// handle the 2 special cases
		if (project.getName().equals(Constants.PLATFROM) || project.getName().equals(CONFIG_DIR)) {
			return true;
		}
		else {
			return Files.exists(Path.of(project.getLocation().toFile().getAbsolutePath(), Constants.EXTENSION_INFO_XML));
		}
	}
	
	public static boolean isAPlatformExtension(IProject project)
	{
		String path = project.getLocation().toFile().getAbsolutePath();
		String binDir = "bin" + File.separator;
		return (path.indexOf(binDir + "ext-") >= 0 || path.indexOf(binDir + Constants.PLATFROM) >= 0);
	}
	
	public static boolean isATemplateExtension(IProject project)
	{
		return project.getLocation().append("extgen.properties").toFile().exists();
	}
	
	public static boolean isACustomerExtension(IProject project)
	{
		return !isAPlatformExtension(project) && !project.getName().equals(CONFIG_DIR);
	}
	
	public static Set<IProject> getAllPlatformProjects()
	{
		final Set<IProject> filteredProjects = new HashSet<>();
		final IProject[] projects = ResourcesPlugin.getWorkspace().getRoot().getProjects();
		for (IProject project : projects)
		{
			if (isAHybrisExtension(project) && isAPlatformExtension(project))
			{
				filteredProjects.add(project);
			}
		}
		return filteredProjects;
	}
	
	public static Set<IProject> getAllCustomerProjects()
	{
		final Set<IProject> filteredProjects = new HashSet<>();
		final IProject[] projects = ResourcesPlugin.getWorkspace().getRoot().getProjects();
		for (IProject project : projects)
		{
			if (isAHybrisExtension(project) && isACustomerExtension(project))
			{
				filteredProjects.add(project);
			}
		}
		return filteredProjects;
	}
	
	public static void addSourceDirectoriesIfExistingForDir(IProgressMonitor monitor, IProject project,
			IJavaProject javaProject, String dir) throws JavaModelException {

		if (project.getFolder(dir).exists()
				&& (!isOnClasspath(project.getFolder(dir), javaProject, IClasspathEntry.CPE_SOURCE))) {
			// check that we don't have the project on the class-path as a source extension
			if (isOnClasspath(project, javaProject, IClasspathEntry.CPE_SOURCE)) {
				removeFromClassPath(project, javaProject, monitor);
			}
			addToClassPath(project.getFolder(dir), IClasspathEntry.CPE_SOURCE, javaProject, monitor);
		}
	}
	
	/**
	 * Add *all* the *currently existing* sources directories to the project.
	 * They will be pruned later in updateExtensionModules().
	 */
	public static void addSourceDirectoriesIfExisting(IProgressMonitor monitor, IProject project, IJavaProject javaProject) throws JavaModelException {
		// fix sources directories (if src and gensrc exist in the project then add then)
		addSourceDirectoriesIfExistingForDir(monitor, project, javaProject, "/src");
		addSourceDirectoriesIfExistingForDir(monitor, project, javaProject, "/gensrc");
		addSourceDirectoriesIfExistingForDir(monitor, project, javaProject, "/testsrc");
		addSourceDirectoriesIfExistingForDir(monitor, project, javaProject, "/web/src");
		addSourceDirectoriesIfExistingForDir(monitor, project, javaProject, "/web/testsrc");
		addSourceDirectoriesIfExistingForDir(monitor, project, javaProject, "/acceleratoraddon/web/src");
	}
	
	/**
	 * Using IJavaProject.isOnClasspath() is not accurate
	 * 
	 * @throws JavaModelException
	 */
	private static boolean isOnClasspath(IResource resource, IJavaProject javaProject, int type)
			throws JavaModelException {
		for (IClasspathEntry classPath : javaProject.getRawClasspath()) {
			if ((classPath.getEntryKind() == type) && resource.getFullPath().equals(classPath.getPath())) {
				return true;
			}
		}
		return false;
	}
	
	private static void removeSourceDirectoryIfNotExsistingForDir(IProgressMonitor monitor, IProject project,
			IJavaProject javaProject, String dir) throws JavaModelException {

		if (!project.getFolder(dir).exists() && javaProject.isOnClasspath(project.getFolder(dir))) {
			removeFromClassPath(project.getFolder(dir), javaProject, monitor);
		}
	}
	
	public static void removeSourceDirectoriesIfNotExisting(IProgressMonitor monitor, IProject project, IJavaProject javaProject) throws JavaModelException {
			
		// fix sources directories (if src and gensrc exist in the project then add then)
		removeSourceDirectoryIfNotExsistingForDir(monitor, project, javaProject, "/src");
		removeSourceDirectoryIfNotExsistingForDir(monitor, project, javaProject, "/gensrc");
		removeSourceDirectoryIfNotExsistingForDir(monitor, project, javaProject, "/testsrc");
		removeSourceDirectoryIfNotExsistingForDir(monitor, project, javaProject, "/acceleratoraddon/web/src");
		removeSourceDirectoryIfNotExsistingForDir(monitor, project, javaProject, "/acceleratoraddon/web/webroot/WEB-INF/tags");
		removeSourceDirectoryIfNotExsistingForDir(monitor, project, javaProject, "/acceleratoraddon/web/webroot/WEB-INF/views");
		removeSourceDirectoryIfNotExsistingForDir(monitor, project, javaProject, "/acceleratoraddon/web/webroot/WEB-INF/tld");
	}
	
	public static void removeFromClassPath(IResource res, IJavaProject javaProject, IProgressMonitor monitor)
			throws JavaModelException {
		List<IClasspathEntry> entries = new LinkedList<>(Arrays.asList(javaProject.getRawClasspath()));

		ListIterator<IClasspathEntry> iterator = entries.listIterator();
		boolean changed = false;
		while (iterator.hasNext()) {
			IClasspathEntry entry = iterator.next();
			if ((entry.getEntryKind() == IClasspathEntry.CPE_SOURCE) && res.getFullPath().equals(entry.getPath())) {
				changed = true;
				if (DEBUG)
					Activator.log("Removing src path [" + res.getFullPath() + "] for project ["
							+ javaProject.getProject().getName() + "]");
				iterator.remove();
			}
		}

		if (changed) {
			setClasspath(entries.toArray(new IClasspathEntry[entries.size()]), javaProject, monitor);
		}
	}
	
	public static void addToClassPath(IResource res, int type, IJavaProject javaProject, IProgressMonitor monitor) throws JavaModelException
	{
		Set<IClasspathEntry> entries = new HashSet<>(Arrays.asList(javaProject.getRawClasspath()));
		IClasspathEntry entry = switch (type) {
		case IClasspathEntry.CPE_LIBRARY: yield JavaCore.newLibraryEntry(res.getFullPath(), null, null, true);
		case IClasspathEntry.CPE_PROJECT: yield JavaCore.newProjectEntry(res.getFullPath(), true);
		case IClasspathEntry.CPE_SOURCE:
		default: yield JavaCore.newSourceEntry(res.getFullPath());
		};
			
		entries.add(entry);
		setClasspath(entries.toArray(new IClasspathEntry[entries.size()]), javaProject, monitor);
	}
	
	public static void setClasspath(IClasspathEntry[] classpath, IJavaProject javaProject, IProgressMonitor monitor) throws JavaModelException
	{
		// backup .classpath
		File classPathFileBak = javaProject.getProject().getFile(".classpath.bak").getLocation().toFile();
		if (!classPathFileBak.exists())
		{
			File classPathFile = javaProject.getProject().getFile(".classpath").getLocation().toFile();
			try {
				Files.copy(Path.of(classPathFile.getAbsolutePath()), Path.of(classPathFileBak.getAbsolutePath()), StandardCopyOption.REPLACE_EXISTING);
			}
			catch (IOException e) {
				// can't back up file but we should continue anyway
				Activator.log("Failed to backup classfile [" + classPathFile.getAbsolutePath() + "]");
			}
		}
		javaProject.setRawClasspath(classpath, monitor);	
	}
	

	public static void removeBuildersFromProject(IProgressMonitor monitor, IProject project) throws CoreException
	{
		final IProjectDescription description = project.getDescription();
		// remove hybris builder
		for (ICommand build : project.getDescription().getBuildSpec())
		{
			if (build.getBuilderName().equals("org.eclipse.jdt.core.javabuilder"))
			{
				description.setBuildSpec(new ICommand[] { build });
				project.setDescription(description, monitor);
				break;
			}
		}	
	}

	public static void setOutputDirectory(IProgressMonitor monitor, IProject project, IJavaProject javaProject) {

		IPath outputLocation = null;
		IPath newOutputLocation = null;
		try {
			outputLocation = javaProject.getOutputLocation();

			// Only change the output location if it is the eclipse default one "bin"
			if ("bin".equals(outputLocation.lastSegment())) {
				newOutputLocation = outputLocation.removeLastSegments(1).append("eclipsebin");
				javaProject.setOutputLocation(newOutputLocation, monitor);
			}
		} catch (JavaModelException e) {
			Activator.logError(String.format("Could not set output directory %s for project %s", outputLocation, project.getName()), e);
		}
	}
}
