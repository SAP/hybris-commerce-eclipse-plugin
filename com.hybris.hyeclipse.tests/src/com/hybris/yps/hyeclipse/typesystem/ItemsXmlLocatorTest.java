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
package com.hybris.yps.hyeclipse.typesystem;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.hybris.hyeclipse.commons.typesystem.TypeSystemSnapshot;
import com.hybris.hyeclipse.commons.typesystem.YAttributeDescriptor;
import com.hybris.hyeclipse.commons.typesystem.YType;
import com.hybris.hyeclipse.ytypesystem.ItemsXmlLocation;
import com.hybris.hyeclipse.ytypesystem.ItemsXmlLocator;

public class ItemsXmlLocatorTest {

	@Rule
	public TemporaryFolder temporary = new TemporaryFolder();

	@Test
	public void findsPrimaryTypeDefinitionAndAttributesAcrossFiles() throws Exception {
		final File coreItems = temporary.newFile("core-items.xml");
		Files.writeString(coreItems.toPath(),
				"<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
						+ "<items>\n"
						+ "  <enumtypes>\n"
						+ "    <enumtype code=\"ArticleApprovalStatus\"/>\n"
						+ "  </enumtypes>\n"
						+ "  <relations>\n"
						+ "    <relation code=\"CategoryProductRelation\" localized=\"false\">\n"
						+ "      <sourceElement type=\"Category\" qualifier=\"categories\" cardinality=\"many\"/>\n"
						+ "      <targetElement type=\"Product\" qualifier=\"products\" cardinality=\"many\"/>\n"
						+ "    </relation>\n"
						+ "  </relations>\n"
						+ "  <itemtypes>\n"
						+ "    <itemtype code=\"GenericItem\" autocreate=\"true\" generate=\"true\">\n"
						+ "      <attributes>\n"
						+ "        <attribute qualifier=\"pk\" type=\"java.lang.Long\"/>\n"
						+ "      </attributes>\n"
						+ "    </itemtype>\n"
						+ "    <itemtype code=\"Product\" extends=\"GenericItem\" autocreate=\"true\" generate=\"true\">\n"
						+ "      <attributes>\n"
						+ "        <attribute qualifier=\"code\" type=\"java.lang.String\"/>\n"
						+ "      </attributes>\n"
						+ "    </itemtype>\n"
						+ "  </itemtypes>\n"
						+ "</items>\n",
				StandardCharsets.UTF_8);

		final File customItems = temporary.newFile("custom-items.xml");
		Files.writeString(customItems.toPath(),
				"<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
						+ "<items>\n"
						+ "  <itemtypes>\n"
						+ "    <itemtype code=\"Product\" autocreate=\"false\" generate=\"false\">\n"
						+ "      <attributes>\n"
						+ "        <attribute qualifier=\"customFlag\" type=\"java.lang.Boolean\"/>\n"
						+ "      </attributes>\n"
						+ "    </itemtype>\n"
						+ "  </itemtypes>\n"
						+ "</items>\n",
				StandardCharsets.UTF_8);

		final YAttributeDescriptor pk = new YAttributeDescriptor("pk", "Long", "de.hybris.GenericItemModel", "GenericItemModel.java", 1);
		final YAttributeDescriptor code = new YAttributeDescriptor("code", "String", "de.hybris.ProductModel", "ProductModel.java", 1);
		final YAttributeDescriptor customFlag = new YAttributeDescriptor("customFlag", "Boolean", "de.hybris.ProductModel", "ProductModel.java", 1);
		final YAttributeDescriptor products = new YAttributeDescriptor("products", "Collection<ProductModel>", "de.hybris.CategoryModel", "CategoryModel.java", 1);

		final YType genericItem = new YType("GenericItem", "de.hybris.GenericItemModel", "", "GenericItemModel.java", 1,
				Collections.singletonList(pk));
		final YType product = new YType("Product", "de.hybris.ProductModel", "de.hybris.GenericItemModel", "ProductModel.java", 1,
				Arrays.asList(pk, code, customFlag));
		final YType category = new YType("Category", "de.hybris.CategoryModel", "de.hybris.GenericItemModel", "CategoryModel.java", 1,
				Arrays.asList(pk, products));
		final TypeSystemSnapshot snapshot = new TypeSystemSnapshot(Arrays.asList(genericItem, product, category));

		final List<File> files = Arrays.asList(customItems, coreItems);
		final ItemsXmlLocator locator = new ItemsXmlLocator();

		final Optional<ItemsXmlLocation> productLoc = locator.findType("Product", files);
		Assert.assertTrue(productLoc.isPresent());
		Assert.assertEquals(coreItems, productLoc.get().getFile());
		Assert.assertEquals(18, productLoc.get().getLine());

		final Optional<ItemsXmlLocation> enumLoc = locator.findType("ArticleApprovalStatus", files);
		Assert.assertTrue(enumLoc.isPresent());
		Assert.assertEquals(coreItems, enumLoc.get().getFile());
		Assert.assertEquals(4, enumLoc.get().getLine());

		final Optional<ItemsXmlLocation> customAttrLoc = locator.findAttribute(product, customFlag, snapshot, files);
		Assert.assertTrue(customAttrLoc.isPresent());
		Assert.assertEquals(customItems, customAttrLoc.get().getFile());
		Assert.assertEquals(6, customAttrLoc.get().getLine());

		final Optional<ItemsXmlLocation> inheritedAttrLoc = locator.findAttribute(product, pk, snapshot, files);
		Assert.assertTrue(inheritedAttrLoc.isPresent());
		Assert.assertEquals(coreItems, inheritedAttrLoc.get().getFile());
		Assert.assertEquals(15, inheritedAttrLoc.get().getLine());

		final Optional<ItemsXmlLocation> relationAttrLoc = locator.findAttribute(category, products, snapshot, files);
		Assert.assertTrue(relationAttrLoc.isPresent());
		Assert.assertEquals(coreItems, relationAttrLoc.get().getFile());
		Assert.assertEquals(9, relationAttrLoc.get().getLine());

		Assert.assertFalse(locator.findType("UnknownType", files).isPresent());
	}
}
