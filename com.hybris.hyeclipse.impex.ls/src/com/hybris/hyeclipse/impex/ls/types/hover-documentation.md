<!-- impex-hover-version: 2 -->

<!-- impex-hover: operation.insert -->
INSERT creates new items. Existing items are not updated.

ImpEx uses its own CSV rules; [RFC 4180](https://www.rfc-editor.org/rfc/rfc4180) is background, not its specification.

<!-- impex-hover: operation.insert_update -->
INSERT_UPDATE creates items or updates existing items identified by unique attributes.

<!-- impex-hover: operation.update -->
UPDATE changes existing items identified by unique attributes.

<!-- impex-hover: operation.remove -->
REMOVE deletes existing items identified by unique attributes.

<!-- impex-hover: header.batchmode -->
Allows UPDATE or REMOVE using a non-unique key to affect multiple items.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.cacheunique -->
Caches unique-key lookups for the type during the header block.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.processor -->
Specifies a custom import processor.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.parallel -->
Controls parallel processing of this header block.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.ignorekeycase -->
Controls case-insensitive comparison of lookup keys.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.unlessexisting -->
For INSERT, skips items that already exist.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.impex.legacy.mode -->
Controls legacy Jalo-mode processing for this block.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.sld.enabled -->
Controls direct persistence in distributed ImpEx.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.disable.interceptor.types -->
Disables specified interceptor types for the block. Use with care.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.disable.interceptor.beans -->
Disables specified interceptor beans for the block. Use with care.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.disable.uniqueattributesvalidator.for.types -->
Disables the unique-attributes validator for specified types. Use with care.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: header.testmode -->
With cacheUnique, checks cached lookup results against the database.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.unique -->
Marks this attribute as part of the lookup key.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.allownull -->
Allows null for a mandatory attribute.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.ignorenull -->
Skips null collection elements.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.default -->
Specifies a default value for an empty cell.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.virtual -->
Defines a virtual column not present in data rows, typically using a default.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.lang -->
Specifies the language for a localized attribute.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.translator -->
Specifies a custom value translator.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.celldecorator -->
Specifies a custom cell decorator.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.dateformat -->
Specifies the date parsing format.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.numberformat -->
Specifies the number parsing format.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.collection-delimiter -->
Specifies the delimiter between collection elements.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.path-delimiter -->
Specifies the delimiter between components of a reference path.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.key2value-delimiter -->
Specifies the delimiter between a map key and value.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.map-delimiter -->
Specifies the delimiter between map entries.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.mode -->
Specifies the collection update mode: append, remove, or merge.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.query-chunk-size -->
Controls query chunking for collection elements in this column.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.forcewrite -->
Allows writing an otherwise non-writable attribute; use with care.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.pos -->
Specifies an explicit data-column position.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.alias -->
Specifies the column name used on export.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.sourcesystemid -->
Specifies a source system identifier for external import keys.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: column.pkfromexternalimportkey -->
Controls primary-key resolution from an external import key.

[SAP Commerce 2211 modifier API](https://help.sap.com/doc/5981aa9b2c424a6cabec5906d38c7875/2211.8/en-US/de/hybris/platform/impex/constants/ImpExConstants.Syntax.Modifier.html)

<!-- impex-hover: value.boolean.true -->
Enables this boolean modifier.

<!-- impex-hover: value.boolean.false -->
Disables this boolean modifier.

<!-- impex-hover: value.mode.append -->
Adds collection elements using append mode.

<!-- impex-hover: value.mode.remove -->
Removes collection elements using remove mode.

<!-- impex-hover: value.mode.merge -->
Merges collection elements using merge mode.
