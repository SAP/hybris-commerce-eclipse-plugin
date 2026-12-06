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
package com.hybris.hyeclipse.ytypesystem;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.hybris.hyeclipse.commons.config.ExtensionConfig;
import com.hybris.hyeclipse.commons.config.SystemConfig;
import com.hybris.hyeclipse.commons.typesystem.TypeSystemSnapshot;
import com.hybris.hyeclipse.commons.typesystem.YAttributeDescriptor;
import com.hybris.hyeclipse.commons.typesystem.YType;
import com.hybris.hyeclipse.commons.validation.ValidationService;
import com.hybris.hyeclipse.commons.validation.ValidationXml;

/**
 * Locates type and attribute definitions in {@code *-items.xml} files.
 */
public final class ItemsXmlLocator {

	private static final String[] FALLBACK_TYPE_TAGS = {
			"enumtype", "collectiontype", "maptype", "relation"
	};

	private final Map<File, CachedDocument> cache = new HashMap<>();

	/**
	 * Collects {@code *-items.xml} files in extension order from the given system configuration.
	 *
	 * @param config imported system configuration, or {@code null}
	 * @return ordered list of existing {@code *-items.xml} files
	 */
	public static List<File> collectItemsFiles(final SystemConfig config) {
		final List<File> files = new ArrayList<>();
		if (config == null) {
			return files;
		}
		for (final ExtensionConfig extension : config.getExtensionsInOrder()) {
			final File file = ValidationService.itemsFile(extension);
			if (file != null && file.isFile()) {
				files.add(file);
			}
		}
		return files;
	}

	/**
	 * Finds the {@code *-items.xml} definition for a type code.
	 *
	 * @param typeCode Commerce type code
	 * @param itemsFiles {@code *-items.xml} files to search
	 * @return matching file and one-based line number, or empty if not found
	 */
	public Optional<ItemsXmlLocation> findType(final String typeCode, final List<File> itemsFiles) {
		return findType(typeCode, itemsFiles, new NullProgressMonitor());
	}

	/**
	 * Finds the {@code *-items.xml} definition for a type code.
	 *
	 * @param typeCode Commerce type code
	 * @param itemsFiles {@code *-items.xml} files to search
	 * @param monitor progress and cancellation monitor
	 * @return matching file and one-based line number, or empty if not found
	 */
	public Optional<ItemsXmlLocation> findType(final String typeCode, final List<File> itemsFiles,
			final IProgressMonitor monitor) {
		if (typeCode == null || typeCode.isEmpty() || itemsFiles == null || itemsFiles.isEmpty()) {
			return Optional.empty();
		}
		ItemsXmlLocation fallbackItemType = null;
		ItemsXmlLocation fallbackOtherType = null;
		for (final File file : itemsFiles) {
			if (monitor != null && monitor.isCanceled()) {
				return Optional.empty();
			}
			final Document document = parse(file, monitor);
			if (document == null) {
				continue;
			}
			final NodeList itemTypes = document.getElementsByTagName("itemtype");
			for (int i = 0; i < itemTypes.getLength(); i++) {
				final Element element = (Element) itemTypes.item(i);
				if (typeCode.equals(element.getAttribute("code"))) {
					final ItemsXmlLocation location = new ItemsXmlLocation(file, ValidationXml.line(element));
					if (!"false".equals(element.getAttribute("autocreate"))) {
						return Optional.of(location);
					}
					if (fallbackItemType == null) {
						fallbackItemType = location;
					}
				}
			}
			if (fallbackOtherType == null) {
				fallbackOtherType = findFallbackTypeTag(document, file, typeCode);
			}
		}
		if (fallbackItemType != null) {
			return Optional.of(fallbackItemType);
		}
		return Optional.ofNullable(fallbackOtherType);
	}

	/**
	 * Finds the {@code *-items.xml} definition for an attribute of a type.
	 *
	 * @param ownerType type displaying the attribute
	 * @param attribute attribute descriptor
	 * @param snapshot current type system snapshot (used to resolve declaring class to type code)
	 * @param itemsFiles {@code *-items.xml} files to search
	 * @return matching file and one-based line number, or empty if not found
	 */
	public Optional<ItemsXmlLocation> findAttribute(final YType ownerType, final YAttributeDescriptor attribute,
			final TypeSystemSnapshot snapshot, final List<File> itemsFiles) {
		return findAttribute(ownerType, attribute, snapshot, itemsFiles, new NullProgressMonitor());
	}

	/**
	 * Finds the {@code *-items.xml} definition for an attribute of a type.
	 *
	 * @param ownerType type displaying the attribute
	 * @param attribute attribute descriptor
	 * @param snapshot current type system snapshot (used to resolve declaring class to type code)
	 * @param itemsFiles {@code *-items.xml} files to search
	 * @param monitor progress and cancellation monitor
	 * @return matching file and one-based line number, or empty if not found
	 */
	public Optional<ItemsXmlLocation> findAttribute(final YType ownerType, final YAttributeDescriptor attribute,
			final TypeSystemSnapshot snapshot, final List<File> itemsFiles, final IProgressMonitor monitor) {
		if (attribute == null || itemsFiles == null || itemsFiles.isEmpty()) {
			return Optional.empty();
		}
		final String qualifier = attribute.getQualifier();
		if (qualifier == null || qualifier.isEmpty()) {
			return Optional.empty();
		}
		final Set<String> candidateTypeCodes = resolveCandidateTypeCodes(ownerType, attribute, snapshot);
		for (final String typeCode : candidateTypeCodes) {
			final Optional<ItemsXmlLocation> found = findAttributeInType(typeCode, qualifier, itemsFiles, monitor);
			if (found.isPresent()) {
				return found;
			}
		}
		return Optional.empty();
	}

	private Optional<ItemsXmlLocation> findAttributeInType(final String typeCode, final String qualifier,
			final List<File> itemsFiles, final IProgressMonitor monitor) {
		for (final File file : itemsFiles) {
			if (monitor != null && monitor.isCanceled()) {
				return Optional.empty();
			}
			final Document document = parse(file, monitor);
			if (document == null) {
				continue;
			}
			final NodeList itemTypes = document.getElementsByTagName("itemtype");
			for (int i = 0; i < itemTypes.getLength(); i++) {
				final Element itemType = (Element) itemTypes.item(i);
				if (!typeCode.equals(itemType.getAttribute("code"))) {
					continue;
				}
				final NodeList attributes = itemType.getElementsByTagName("attribute");
				for (int j = 0; j < attributes.getLength(); j++) {
					final Element attr = (Element) attributes.item(j);
					if (qualifier.equals(attr.getAttribute("qualifier"))) {
						return Optional.of(new ItemsXmlLocation(file, ValidationXml.line(attr)));
					}
				}
			}
			final Optional<ItemsXmlLocation> relationLocation = findRelationAttribute(document, file, typeCode,
					qualifier);
			if (relationLocation.isPresent()) {
				return relationLocation;
			}
		}
		return Optional.empty();
	}

	private static Optional<ItemsXmlLocation> findRelationAttribute(final Document document, final File file,
			final String typeCode, final String qualifier) {
		final NodeList relations = document.getElementsByTagName("relation");
		for (int i = 0; i < relations.getLength(); i++) {
			final Element relation = (Element) relations.item(i);
			final Element source = firstChildElement(relation, "sourceElement");
			final Element target = firstChildElement(relation, "targetElement");
			if (source != null && target != null) {
				if (typeCode.equals(target.getAttribute("type"))
						&& qualifier.equals(source.getAttribute("qualifier"))) {
					return Optional.of(new ItemsXmlLocation(file, ValidationXml.line(source)));
				}
				if (typeCode.equals(source.getAttribute("type"))
						&& qualifier.equals(target.getAttribute("qualifier"))) {
					return Optional.of(new ItemsXmlLocation(file, ValidationXml.line(target)));
				}
			}
		}
		return Optional.empty();
	}

	private static Element firstChildElement(final Element parent, final String tagName) {
		final NodeList nodes = parent.getElementsByTagName(tagName);
		return nodes.getLength() > 0 ? (Element) nodes.item(0) : null;
	}

	private static ItemsXmlLocation findFallbackTypeTag(final Document document, final File file,
			final String typeCode) {
		for (final String tag : FALLBACK_TYPE_TAGS) {
			final NodeList nodes = document.getElementsByTagName(tag);
			for (int i = 0; i < nodes.getLength(); i++) {
				final Element element = (Element) nodes.item(i);
				if (typeCode.equals(element.getAttribute("code"))) {
					return new ItemsXmlLocation(file, ValidationXml.line(element));
				}
			}
		}
		return null;
	}

	private static Set<String> resolveCandidateTypeCodes(final YType ownerType, final YAttributeDescriptor attribute,
			final TypeSystemSnapshot snapshot) {
		final Set<String> codes = new LinkedHashSet<>();
		final String declaringClass = attribute.getDeclaringClass();
		if (snapshot != null && declaringClass != null && !declaringClass.isEmpty()) {
			for (final YType type : snapshot.getTypes()) {
				if (declaringClass.equals(type.getJavaClassName())) {
					codes.add(type.getCode());
					break;
				}
			}
		}
		if (ownerType != null && ownerType.getCode() != null && !ownerType.getCode().isEmpty()) {
			codes.add(ownerType.getCode());
		}
		return codes;
	}

	private synchronized Document parse(final File file, final IProgressMonitor monitor) {
		if (file == null || !file.isFile()) {
			return null;
		}
		final long lastModified = file.lastModified();
		final CachedDocument cached = cache.get(file);
		if (cached != null && cached.lastModified == lastModified) {
			return cached.document;
		}
		try (final InputStream input = Files.newInputStream(file.toPath())) {
			final Document document = ValidationXml.parse(input, monitor);
			cache.put(file, new CachedDocument(lastModified, document));
			return document;
		} catch (IOException e) {
			return null;
		}
	}

	private static final class CachedDocument {
		private final long lastModified;
		private final Document document;

		private CachedDocument(final long lastModified, final Document document) {
			this.lastModified = lastModified;
			this.document = document;
		}
	}
}
