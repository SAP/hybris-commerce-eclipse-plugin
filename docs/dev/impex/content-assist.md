# ImpEx editor content assist

Use **Ctrl+Space** in an `.impex` file to request context-sensitive proposals. The
language server analyzes the open document and the indexed Commerce metadata; it
does not execute ImpEx or ask the Commerce runtime to validate an import.

## What is proposed

| Caret context | Proposals | Example |
| --- | --- | --- |
| Operation at the start of a header | `INSERT`, `INSERT_UPDATE`, `REMOVE`, `UPDATE` | `INS|` |
| Type after an operation | Indexed type codes; detail shows the generated Java class | `INSERT_UPDATE Pro|duct;code` |
| Attribute column in a header | Attributes of the resolved type, including inherited attributes | `INSERT Product;na|me` |
| Nested reference column | Attributes of the referenced type | `INSERT Product;catalogVersion(catalog(i|d),version)` |
| Explicit type path in a reference | Attributes at that explicit path | `INSERT Product;catalogVersion(CatalogVersion.v|ersion)` |
| Header modifier inside `[...]` | Header modifier names | `INSERT Product[pa|` |
| Column modifier inside `[...]` | Column modifier names | `INSERT Product;code[un|` |
| Supported modifier value after `=` | Boolean values or collection mode values | `INSERT Product;code[unique=tr|` |
| `$`-prefixed token | Macro definitions earlier in this document | `$catalog=main\nINSERT Product;code[default=$ca|]` |

Type and attribute completions use indexed model metadata. Attribute names are
available only when the type/reference context can be resolved safely. Nested
reference completion follows indexed accessor Java types; ambiguous or unknown
types are not guessed. Explicit type paths can disambiguate a reference.

## Modifier proposals

Header modifiers:

`batchmode`, `cacheUnique`, `processor`, `parallel`, `ignoreKeyCase`,
`unlessExisting`, `impex.legacy.mode`, `sld.enabled`, `disable.interceptor.types`,
`disable.interceptor.beans`, `disable.UniqueAttributesValidator.for.types`,
`testMode`.

Column modifiers:

`unique`, `allownull`, `ignorenull`, `default`, `virtual`, `lang`, `translator`,
`cellDecorator`, `dateformat`, `numberformat`, `collection-delimiter`,
`path-delimiter`, `key2value-delimiter`, `map-delimiter`, `mode`,
`query-chunk-size`, `forceWrite`, `pos`, `alias`, `sourceSystemId`,
`pkFromExternalImportKey`.

For `mode`, the server proposes `append`, `remove`, and `merge`. It proposes
`true` and `false` for this selected set of boolean modifiers: `unique`,
`allownull`, `ignorenull`, `virtual`, `forceWrite`, `pkFromExternalImportKey`,
`batchmode`, `cacheUnique`, `parallel`, `ignoreKeyCase`, `unlessExisting`,
`impex.legacy.mode`, `sld.enabled`, and `testMode`. It does not infer arbitrary
modifier values such as translator class names, date formats, or `default` text.

## Matching and limits

- Prefix matching is case-insensitive. The selected proposal replaces the token
  under the caret, including the token suffix when the caret is in the middle.
- Up to 200 proposals are returned. If there are more, the list is marked
  incomplete so the client can request a narrower result as the prefix is typed.
- Indexed type/attribute proposals depend on the current workspace index. The
  index currently covers the supported `platform` project scope; it is not a
  general multi-platform or external-extension index.
- Missing or unknown model metadata does not suppress operation and modifier
  proposals, but it means type-dependent attribute proposals may be empty.

## Contexts that are intentionally not completed

Comments and script records do not receive type or macro proposals. Ordinary
data rows are not treated as header attribute contexts. Multiline and
backslash-continued records, quoted or macro-expanded header structures, and
unresolved reference types are handled conservatively and may produce no
proposals. A `$`-prefixed token is treated as a macro context, but only
definitions earlier in the open document are offered; later definitions are
not visible to completion. Macro values are not expanded or evaluated.

Completion is syntax assistance based on a bounded lexical scan and indexed
metadata, not a full ImpEx parser. It does not validate modifier applicability,
translator behavior, data values, import outcomes, or runtime-dependent rules.

## Package versions and offline use

This reference is distributed in a versioned package. Its local package version
is recorded in `content-assist-package.properties`. The checked-in Markdown is
always available offline. The project Pages deployment publishes the current
versioned archive and a manifest; run `make docs-package` to build them locally.
`python3 docs/dev/impex/impex-content-assist.py` selects that
archive only when it is newer than the local version and verifies its SHA-256
before extracting it. If the network is unavailable, the remote manifest is
invalid, or no newer version exists, the tool selects this local document.

From the repository root, run:

```bash
python3 docs/dev/impex/impex-content-assist.py
```

The tool prints the selected document path. It never replaces the checked-in
reference or treats an unverified download as a valid package.

The generated package is written to `impex-content-assist/<version>.zip` and
the Pages lookup manifest to `impex-content-assist/latest.json`. Keep the
versioned ZIPs and latest manifest together when publishing; GitHub Pages serves
the committed files from the repository root.