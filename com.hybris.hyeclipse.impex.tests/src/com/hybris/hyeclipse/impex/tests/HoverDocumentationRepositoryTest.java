/*******************************************************************************
 * Copyright 2020 SAP
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy at http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *******************************************************************************/
package com.hybris.hyeclipse.impex.tests;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.hybris.hyeclipse.impex.ls.types.HoverDocumentation;
import com.hybris.hyeclipse.impex.lsp.HoverDocumentationRepository;

public class HoverDocumentationRepositoryTest {

	@Rule
	public TemporaryFolder temporary = new TemporaryFolder();

	@Test
	public void newerCompleteCatalogIsCachedAndInvalidOrOlderCatalogsAreIgnored() throws Exception {
		final Path cache = temporary.getRoot().toPath().resolve("cache/catalog.md");
		final String bundled;
		try (InputStream input = HoverDocumentation.class.getResourceAsStream("hover-documentation.md")) {
			Assert.assertNotNull(input);
			bundled = new String(input.readAllBytes(), StandardCharsets.UTF_8);
		}
		try (HoverDocumentationRepository repository = new HoverDocumentationRepository()) {
			Assert.assertEquals(2, repository.get().getVersion());
			Assert.assertFalse(repository.accept(bytes(bundled), cache));
			Assert.assertFalse(repository.accept(bytes("<!-- impex-hover-version: 3 -->\n<!-- impex-hover: operation.insert -->\nIncomplete\n"), cache));
			final String updated = bundled.replace("impex-hover-version: 2", "impex-hover-version: 3")
					.replace("INSERT creates new items.", "Updated INSERT documentation.");
			Assert.assertTrue(repository.accept(bytes(updated), cache));
			Assert.assertTrue(Files.isRegularFile(cache));
			Assert.assertEquals(3, repository.get().getVersion());
			Assert.assertTrue(repository.get().get("operation.INSERT").contains("Updated"));
			try {
				repository.accept(bytes("<!-- impex-hover-version: not-a-number -->\n"), cache);
				Assert.fail("Invalid catalog must be rejected");
			} catch (final IOException expected) {
				Assert.assertEquals(3, repository.get().getVersion());
			}
			Assert.assertFalse(repository.accept(bytes(bundled), cache));
		}
		try (HoverDocumentationRepository restored = new HoverDocumentationRepository();
				InputStream input = Files.newInputStream(cache)) {
			Assert.assertTrue(restored.accept(input, null));
			Assert.assertEquals(3, restored.get().getVersion());
		}
	}

	@Test
	public void rejectsMalformedAndDuplicateEntries() throws Exception {
		for (final String content : new String[] {
				"<!-- impex-hover-version: 2 -->\n<!-- impex-hover: operation.insert -->\na\n<!-- impex-hover: operation.insert -->\nb",
				"<!-- impex-hover-version: 2 -->\n<!-- impex-hover: operation.insert -->\n"}) {
			try {
				HoverDocumentation.read(bytes(content));
				Assert.fail("Invalid catalog must be rejected");
			} catch (final IOException expected) {
				// Expected.
			}
		}
	}

	private InputStream bytes(final String text) {
		return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
	}
}