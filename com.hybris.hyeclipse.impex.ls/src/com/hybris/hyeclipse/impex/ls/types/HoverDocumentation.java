/*******************************************************************************
 * Copyright 2020 SAP
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy at http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *******************************************************************************/
package com.hybris.hyeclipse.impex.ls.types;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/** Immutable, versioned plain-text descriptions used by ImpEx hover. */
public final class HoverDocumentation {

	private static final int MAX_BYTES = 256 * 1024;
	private final long version;
	private final Map<String, String> entries;

	private HoverDocumentation(final long version, final Map<String, String> entries) {
		this.version = version;
		this.entries = Collections.unmodifiableMap(entries);
	}

	/** Loads the catalog packaged in the language-server bundle. */
	public static HoverDocumentation bundled() {
		try (InputStream input = HoverDocumentation.class.getResourceAsStream("hover-documentation.properties")) { //$NON-NLS-1$
			if (input == null) {
				throw new IllegalStateException("Bundled hover documentation is missing"); //$NON-NLS-1$
			}
			return read(input);
		} catch (final IOException e) {
			throw new IllegalStateException("Bundled hover documentation is invalid", e); //$NON-NLS-1$
		}
	}

	/** Reads and validates a bounded UTF-8 properties catalog. */
	public static HoverDocumentation read(final InputStream input) throws IOException {
		final byte[] bytes = input.readNBytes(MAX_BYTES + 1);
		if (bytes.length > MAX_BYTES) {
			throw new IOException("Hover documentation exceeds size limit"); //$NON-NLS-1$
		}
		final Properties properties = new Properties();
		try {
			properties.load(new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8));
			final long version = Long.parseLong(properties.getProperty("version", "")); //$NON-NLS-1$ //$NON-NLS-2$
			if (version < 1) {
				throw new IllegalArgumentException("Invalid version"); //$NON-NLS-1$
			}
			final Map<String, String> entries = new HashMap<>();
			for (final String key : properties.stringPropertyNames()) {
				if (!"version".equals(key)) { //$NON-NLS-1$
					final String value = properties.getProperty(key).trim();
					if (!key.equals(key.toLowerCase(Locale.ROOT)) || value.isEmpty() || value.length() > 2048) {
						throw new IllegalArgumentException("Invalid documentation entry"); //$NON-NLS-1$
					}
					entries.put(key, value);
				}
			}
			if (entries.isEmpty()) {
				throw new IllegalArgumentException("Empty documentation catalog"); //$NON-NLS-1$
			}
			return new HoverDocumentation(version, entries);
		} catch (final IllegalArgumentException e) {
			throw new IOException("Invalid hover documentation catalog", e); //$NON-NLS-1$
		}
	}

	/** @return catalog revision; higher numbers represent newer catalogs */
	public long getVersion() {
		return version;
	}

	/** @return description for the case-insensitive key, or null if absent */
	public String get(final String key) {
		return entries.get(key.toLowerCase(Locale.ROOT));
	}

	/** A newer catalog may extend but must not omit entries in the bundled catalog. */
	public boolean covers(final HoverDocumentation baseline) {
		return entries.keySet().containsAll(baseline.entries.keySet());
	}
}