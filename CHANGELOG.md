# Changelog

## v22.11.1 (release candidate; not published)

- Add a Type System view backed by cached, background indexing of generated Commerce models, refreshed after builds and imports.
- Index and store the type system once when an import finishes instead of after every build; add **SAP > Re-index Type System** to rescan the generated models manually.
- Replace the legacy ImpEx editor bundle with Generic Editor/TM4E/LSP4E support; make **ImpEx Editor** the default for `.impex` files while preserving the new-file wizard command and shortcut.
- Add indexed type and attribute content assist, navigation, and Markdown hover documentation; existing workspaces may need to reselect the editor and uninstall any independently installed legacy bundle.
- Improve platform import handling and type-system scanning.
- Remove the HAC connection bundle (trust-all TLS, plain-text default credentials, outdated HttpClient/jsoup), the unbuilt property-configuration bundle, and the EMF beans editor and Beans Generation Wizard.
- Use Apache Commons IO and Lang 3 from the Eclipse release instead of bundled 2016/2017 copies (commons-io 2.5 is affected by CVE-2021-29425); the update site now references the Eclipse 2026-09 repository so dependencies resolve during installation.
- Stop deleting sources of extension modules that `extensioninfo.xml` does not declare; remove HMC module handling.
- JUnit integration launches no longer bundle SAP Commerce binaries, keep `@RunWith` runners and run only the selected test method.
- Merge the TSV Extended bundle into the TSV bundle; existing markers, commands and preferences keep working.
- Extension wizard waits for the generating Ant build, can be cancelled and no longer blocks the UI thread.
- Build, import and synchronize actions run as cancellable jobs and restore workspace auto-build afterwards.
- Remove Spring IDE bean fixing, the unused Ant importer and Ant/debug UI dependencies.
- Add CI (build, tests, JaCoCo coverage, REUSE) and CodeQL workflows; jars are now reproducible.

### Distribution and verification

This release candidate has not been published. GitHub publication is pending an
authorized signed build. `mvn clean verify` passed on Java 21 against the Eclipse
2026-09 target platform. Interactive installation and real Commerce workspace
smoke tests have not been performed.

## v22.11.0 (18/11/2026)

- Modernize Java 21 source code and update build tooling.
- Move the TSV menu under the SAP menu.
- Update SAP Commerce Cloud help and community links.
- Remove the broken **Build extension** context menu and obsolete bundle-packaging code.
- Add GitHub Pages documentation and byte-preserving Eclipse p2 hosting.

### Distribution and verification

This release is published to the personal fork at
https://github.com/mikolayek/hybris-commerce-eclipse-plugin/releases/tag/v22.11.0.
The feature and plugin JARs are **unsigned**; signing was explicitly waived for this release.
SHA-256 checksums verify downloaded bytes, not publisher identity.

Requires Java 21 to run Eclipse. Built against the Eclipse 2026-09 target platform
with Maven 3.9.16 and Tycho 5.0.4. All 91 Equinox tests passed. Interactive installation
and real Commerce workspace smoke tests were not performed for this release.

Download the update-site ZIP from the fork release and use Eclipse's
**Help → Install New Software… → Add… → Archive…** option.
The hosted Pages update site will change only after the release snapshot is merged into `master`.

## v22.08 Improvements in Project Import (5/8/2022)

- [**closed**] Issue Raised on project Import [#111](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/111)

## What's Changed
* Bump sonar-maven-plugin from 3.9.0.2155 to 3.9.1.2184 by @dependabot in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/98
* Bump tycho-version from 2.5.0 to 2.7.0 by @dependabot in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/101
* update the dep5 file by @ajinkyapatil8190 in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/105
* reuse compliance by @ajinkyapatil8190 in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/104
* Bump tycho-version from 2.7.0 to 2.7.3 by @dependabot in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/107
* Bump maven-enforcer-plugin from 3.0.0 to 3.1.0 by @dependabot in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/109
* fixing issues with importing commerce projects locally by @mikolayek in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/113

## New Contributors
* @ajinkyapatil8190 made their first contribution in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/105

**Full Changelog**: https://github.com/SAP/hybris-commerce-eclipse-plugin/compare/v2110...22.08


## v21.10.0 (23/10/2021)
## What's Changed
* fixing issues with linux x32 arch by @mikolayek in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/96
* Bump tycho-version from 2.4.0 to 2.5.0 by @dependabot in https://github.com/SAP/hybris-commerce-eclipse-plugin/pull/97


**Full Changelog**: https://github.com/SAP/hybris-commerce-eclipse-plugin/compare/v1.5.7...v2110
---

## v1.5.7 (21/09/2021)
- [**closed**] Unable to install the plugin [#91](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/91)
- [**closed**] [rl-reuse_tool-4] Violation against OSS Rules of Play [#86](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/86)
- [**closed**] [rl-reuse_tool-3] Violation against OSS Rules of Play [#85](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/85)
- [**closed**] [rl-reuse_tool-1] Violation against OSS Rules of Play [#84](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/84)
- [**closed**] [rl-license_file-3] Violation against OSS Rules of Play [#83](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/83)
- [**closed**] [rl-reuse_tool-1] Licensing information in README is not existing or incomplete. A reference to the REUSE tool is required! [#81](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/81)
- [**closed**] [rl-license_file-3] License still seems to contain an API section. This section needs to be removed! [#78](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/78)
- [**closed**] Unsupported Class Version Error by Import Hybris Platform with Plugin [#67](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/67)
- [**bug**] withdraw temporarily tsv functionality from menu [#61](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/61)
- [**bug**] Problem with impex editor [#58](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/58)
- [**closed**] NumberFormatException when importing platform [#52](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/52)
- [**closed**] Error when Importing project [#48](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/48)
- [**closed**] Provide descriptive error on importing [#47](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/47)
- [**closed**] provide documentation for compatible eclipse IDE java version to SAP Commerce [#46](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/46)
- [**closed**] Error when Syncing Platform [#44](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/44)
- [**closed**] Working set are not populated correctly with version 1905 [#39](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/39)
- [**closed**] add platform home validation during import [#38](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/38)
- [**closed**] re-creating project in custom extensions [#37](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/37)
- [**bug**] Attribute "startStopThreads" was already specified for element "Host". [#35](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/35)
- [**closed**] Issues with importing hybris 1905 project [#34](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/34)
- [**closed**] Impex formatter formats last opened file, not the focused file [#30](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/30)
- [**closed**] Impex formatting breaking on eclipse oxygen  [#29](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/29)
- [**closed**] StartStopThreads duplicated in server.xml for 6.7 [#28](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/28)
- [**closed**] Egit integration doesn't work anymore after plugin installation [#24](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/24)
- [**closed**] Fix versioning to match the release page on ALF [#22](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/22)
- [**closed**] Skipping jars fron TLD Scanning breaks HAC [#17](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/17)
- [**closed**] Empty "Attach Sources" pane during import wizard [#16](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/16)
- [**closed**] Import workspace fails with windows [#13](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/13)
- [**closed**] Source packages don't show due to bad file extension filter [#7](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/7)
- [**closed**] Oxygen Compatibility [#6](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/6)
- [**closed**] Creating a new extension without a package name creates and error [#2](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/2)
- [**closed**] create an update site on github pages [#1](https://github.com/SAP/hybris-commerce-eclipse-plugin/issues/1)

---

## 1.5.5 (04/12/2020)
- [bumping version to 1.5.5](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/60912d240f5bde234aa41fb0785e59703e492aca) - @mikolayek
- [fixing #48 issue with white-spaces in eclipse file path](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/b3b6e9f166c54d221582561930245e4e4c5085e1) - @mikolayek
- [remove unused imports](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/f92abdd5334e7b02edc6ab095a091dfa4fae0d7e) - @mikolayek
- [fixing sonar issues](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/5b4bb92fc300f2142985c5b8065bf73a7ad0c880) - @mikolayek
- [fixed misspells](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/2d30cadf30e7cabde254e4da9fae652f050a7b8c) - @mikolayek
- [bumping version to 1.5.5-SNAPSHOT](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/718010de28f8b8ea221cec32658402d98879b8ce) - @mikolayek

---

## 1.5.4 (25/10/2020)
Release 1.5.4. contains fix #30 which is related to impex formatting.

- [bumping version to 1.5.5-SNAPSHOT](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/1a53702f7cbf7104b135400a380cbbfdc6a02a35) - @mikolayek
- [bumping version to 1.5.4](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/cf7320eb141cb87fe8cfe2d246b16f4cfe15403b) - @mikolayek
- [Impex formatter formats last opened file, not the focused file #30](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/2f2da8f79d8b26dcd022e67256e09c12e98f569f) - @janoskovac
- [bumping version to 1.5.4-SNAPSHOT](https://github.com/SAP/hybris-commerce-eclipse-plugin/commit/90bd4b70eaf3810f869c5a4423339b7eb3bdbdb2) - @mikolayek

---

## Minor UX changes (04/10/2020)
TSV functionality has been removed from menu until it is fixed.
There is a need for fundamental change in that functionality due to that it is better to remove it completely from menu and provide plugin without issues.
---

## Support for 2020-09 (26/09/2020)
Release introduces fix for removed class from Eclipse API and has been tested with latest Eclipse version 2020-09
---

## Introduce support for older versions from pre-SAP era (15/09/2020)
* Fix for handling platform versions from Hybris times e.g. 6.5.0.3 during import process
---

## review with 1905 and 2005 releases (10/09/2020)
This version has been tested with Java11 SAP Commerce versions
---

## minor bugfixes (06/02/2020)
With this release some minor changes have been introduced:
- new plugin documentation
- sonar setup
- added travis CI integration
---

## v1.3 (17/03/2017)
* Create New Extension wizard
* Type System Validation
* Build a single Extension
* Beans definition (DTO) generator
* Improved Working Set generator
* Fix for "Refresh and build" action
* Improved Extension Importer
* Help links
