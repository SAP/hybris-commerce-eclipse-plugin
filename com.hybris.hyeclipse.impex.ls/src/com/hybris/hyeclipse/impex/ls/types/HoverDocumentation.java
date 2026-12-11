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

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Immutable, versioned Markdown descriptions used by ImpEx hover. */
public final class HoverDocumentation {

	private static final int MAX_BYTES = 256 * 1024;
	private static final Pattern VERSION = Pattern.compile("\\A<!-- impex-hover-version: ([0-9]+) -->\\s*\\n"); //$NON-NLS-1$
	private static final Pattern ENTRY = Pattern.compile("(?m)^<!-- impex-hover: ([a-z0-9._-]+) -->[ \\t]*$"); //$NON-NLS-1$
	private final long version;
	private final Map<String, String> entries;

	private HoverDocumentation(final long version, final Map<String, String> entries) {
		this.version = version;
		this.entries = Collections.unmodifiableMap(entries);
	}

	/** Loads the catalog packaged in the language-server bundle. */
	public static HoverDocumentation bundled() {
		try (InputStream input = HoverDocumentation.class.getResourceAsStream("hover-documentation.md")) { //$NON-NLS-1$
			if (input == null) {
				throw new IllegalStateException("Bundled hover documentation is missing"); //$NON-NLS-1$
			}
			return read(input);
		} catch (final IOException e) {
			throw new IllegalStateException("Bundled hover documentation is invalid", e); //$NON-NLS-1$
		}
	}

	/** Reads and validates a bounded UTF-8 Markdown catalog. */
	public static HoverDocumentation read(final InputStream input) throws IOException {
		final byte[] bytes = input.readNBytes(MAX_BYTES + 1);
		if (bytes.length > MAX_BYTES) {
			throw new IOException("Hover documentation exceeds size limit"); //$NON-NLS-1$
		}
		try {
			final String text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
					.onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
					.replace("\r\n", "\n"); //$NON-NLS-1$ //$NON-NLS-2$
			final Matcher versionHeader = VERSION.matcher(text);
			if (!versionHeader.find()) {
				throw new IllegalArgumentException("Missing documentation version"); //$NON-NLS-1$
			}
			final long version = Long.parseLong(versionHeader.group(1));
			if (version < 1) {
				throw new IllegalArgumentException("Invalid version"); //$NON-NLS-1$
			}
			final Map<String, String> entries = new HashMap<>();
			final Matcher marker = ENTRY.matcher(text);
			int start = versionHeader.end();
			String key = null;
			while (marker.find()) {
				if (key == null) {
					if (!text.substring(start, marker.start()).trim().isEmpty()) {
						throw new IllegalArgumentException("Unexpected text before first entry"); //$NON-NLS-1$
					}
				} else {
					add(entries, key, text.substring(start, marker.start()));
				}
				key = marker.group(1);
				start = marker.end();
			}
			if (key == null) {
				throw new IllegalArgumentException("Empty documentation catalog"); //$NON-NLS-1$
			}
			add(entries, key, text.substring(start));
			return new HoverDocumentation(version, entries);
		} catch (final IllegalArgumentException | CharacterCodingException e) {
			throw new IOException("Invalid hover documentation catalog", e); //$NON-NLS-1$
		}
	}

	private static void add(final Map<String, String> entries, final String key, final String content) {
		final String value = content.trim();
		if (value.isEmpty() || value.length() > 2048 || entries.putIfAbsent(key, value) != null) {
			throw new IllegalArgumentException("Invalid or duplicate documentation entry"); //$NON-NLS-1$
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