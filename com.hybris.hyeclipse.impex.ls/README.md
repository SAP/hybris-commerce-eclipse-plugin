# ImpEx language server

Non-UI LSP4J bundle, connected in-process through the preview bundle's LSP4E
provider. Full document synchronization, UTF-16 positions, document/range formatting,
completion, definition navigation, hover, and document symbols are advertised.
Quote diagnostics are pushed to the client. The server analyzes open
snapshots and host-supplied metadata; it does not load files, connect to Commerce,
or execute scripts.

## Completion and navigation policy

- Context-specific operation/type names, inherited attributes, nested/collection
  references, explicit type paths, header/column modifiers, boolean/collection-mode
  values, and earlier document-local macro definitions.
- Proposals replace only the current token, including its suffix when typing in
  the middle. At most 200 proposals are returned; truncated lists are marked
  incomplete so a refined prefix can request a narrower result.
- Reference types come from indexed accessor Java types; ambiguous model names
  are not resolved by guessing or stripping a `Model` suffix.
- `TypeSystemProvider` is the host boundary. The Eclipse adapter reuses immutable
  `TypeSystemSnapshot` data and caches its DTO projection until the snapshot changes.
  Source accessibility and URI are resolved by the host when navigation is requested.
- The current shared index supports one project named `platform`. Its standard
  `bin/platform` layout scopes the wider Commerce tree; nonstandard layouts scope
  only the platform project's own directory. Unindexed roots, external extensions,
  closed projects, and ambiguous workspace aliases receive no indexed proposals.
  Do not treat this as full multi-platform indexing support.
- Unknown types and missing indexes retain syntax/modifier/macro proposals without
  speculative attributes or false validation errors. Comments/scripts do not get
  type/macro assistance. Quoted/continued or macro-expanded headers remain unsupported
  for type-context resolution.
- Metadata lookups run on the bounded analysis worker. Document or index changes
  during a request discard obsolete proposals; shutdown cancels pending requests.

## Formatting policy

- Align header/data cells with ASCII spaces at CSV boundaries. This fixed policy
  does not use tabs, regardless of `insertSpaces`/`tabSize` formatting options.
- Retain quoted contents, doubled quotes, empty/trailing cells, record ordering,
  comments, scripts, macro definitions, line endings, and final-newline state.
- Skip an entire block if a data/header record is multiline, backslash-continued,
  malformed, has an unsupported record, or has a different cell count from the
  header. Virtual/pos-dependent layouts may therefore be left unchanged.
- Range formatting affects only complete header blocks contained in the selection.
- Bounds: 4 Mi UTF-16 code units per input/output document, 100,000 logical records,
  512 cells per record, and 256 UTF-16 code units per aligned cell. Oversized/unsafe
  input produces no edits, rather than attempting potentially destructive recovery.
- Language analysis uses a single background worker with at most eight queued requests.
  Closed, superseded, or cancelled requests cannot supply edits for old snapshots.
  LSP4E also rejects results when the editor document's modification stamp changed.

## Hover, outline, and diagnostics

- Hover shows indexed type/attribute details, the current/latest earlier macro
  source definition, or bundled documentation for operation keywords, header
  and column modifiers, and supported modifier values. Definitions are not
  evaluated. Content is bounded to about 2 Ki UTF-16 units. Catalog entries are
  returned in the client's first supported format (Markdown or plain text); when
  no format is advertised their Markdown source is sent as plain text.
  Document-derived type, attribute and macro information is always plain text,
  never interpreted as markup.
- The versioned catalog is `src/com/hybris/hyeclipse/impex/ls/types/hover-documentation.md`.
  Increment the positive integer in `<!-- impex-hover-version: 2 -->` when
  publishing changes. Each `<!-- impex-hover: key -->` marker starts a multiline
  UTF-8 Markdown entry; keys are lowercase operation/header/column/value identifiers.
  Entries may contain links to SAP documentation and external resources; links
  are rendered by the client and are not fetched by the language server. The
  Eclipse host starts with the bundled catalog, restores
  a newer complete cache if available, and checks the project Pages copy once per
  server connection on a background job. Only newer catalogs containing all
  bundled keys are accepted; bad, unavailable or incompatible downloads leave
  the last good snapshot unchanged. Hover requests never wait for the network.
  The HTTPS request contacts the Pages host but sends no document contents; it
  has bounded connection/read timeouts and does not follow redirects. The cache
  is stored in the Eclipse workspace's plugin state directory.
  Pages must be deployed before a newer catalog can be retrieved; the catalog is
  not a Commerce runtime version or a guarantee of runtime compatibility.
- Header/macro symbols identify lexical declarations, not runtime block scopes.
  Header ranges cover declarations only; duplicate macro definitions remain separate
  entries. Flat or hierarchical symbol response formats follow client capabilities.
  At most 1,000 symbols are returned.
- Diagnostics use push notifications, supported by the target LSP4E release.
  A separate single-worker pump coalesces rapid changes per document, checks snapshot
  identity before publication, includes document versions, and clears results on
  correction or close. It does not fill the language-request queue with edit events.
- Only unmatched opening quotes at EOF and unexpected characters after closing
  cell quotes are reported. Ranges point to the opening quote or offending character
  using UTF-16 positions. At most 100 confirmed quote errors are reported per document.
- Unknown types/macros, row/header cell counts, modifiers, translators, scripting,
  and import outcomes are not validated. Oversized/unsupported analysis produces no
  inferred errors. No ImpEx code is executed to compute any result.

Parser rules follow `docs/dev/impex/impex-docs.md`, not RFC 4180: quotes only start
at cell boundaries, doubled quotes are literal, and backslashes do not escape quotes.
The scanner groups continued/multiline records for safety, but does not implement
the full import engine or header execution semantics.

UI/upgrade checks, CSV/header compatibility refinements, and multi-platform indexing
remain outstanding. See [the migration plan](../docs/dev/impex/editor-replacement-plan.md).
