# Releasing

Releases are built and published by `.github/workflows/release.yml`, which calls the
shared release workflow in [WBMJunior-Minecraft/mod-workflows](https://github.com/WBMJunior-Minecraft/mod-workflows).

## Once: the Modrinth project and token

1. The Modrinth project `second-chance-graves` has to exist before the first release
   (the slug `second-chance` belongs to another mod). The workflow uploads versions to it;
   it doesn't create the project or write its description. The description is kept in
   [MODRINTH.md](MODRINTH.md).
2. The `MODRINTH_TOKEN` secret (a Modrinth token with the **Create versions** scope) is set
   once for the whole WBMJunior-Minecraft organization, so this repo needs nothing added.

Without the token, releases still get built and attached to a GitHub release, and the
Modrinth step only does a dry run that lists what it would upload. To pause uploads, add
the Actions variable `MODRINTH_PUBLISH` with the value `false`.

## The 1.21.1 branch

This branch, `1.21.1`, builds Second Chance for Minecraft 1.21.1 on Fabric and NeoForge.
`main` builds 26.x. The two are too far apart to build from the same code, so changes made
on `main` are brought here by hand or with `git cherry-pick`, and both keep the same
`version=`.

## Each release

1. Release the 26.x version from `main` first.
2. Here, set the same `version=` in `gradle.properties` and add its section to `CHANGELOG.md`.
3. Tag the newest commit of this branch with the version and `+1.21.1`:

   ```
   gh api repos/WBMJunior-Minecraft/second-chance-graves/git/refs -f ref=refs/tags/v1.0.0+1.21.1 -f sha=$(gh api repos/WBMJunior-Minecraft/second-chance-graves/commits/1.21.1 --jq .sha)
   ```

The workflow waits for the Build workflow on that commit to pass. Its 2 jars join the `v1.0.0`
GitHub release and go to Modrinth as `1.0.0+1.21.1-fabric` and `1.0.0+1.21.1-neoforge`, listed
for 1.21.1 only. Versions already on Modrinth are skipped, so a failed run can be re-run.
