#!/bin/bash

set -e
set -x

git remote set-url origin "git@gitlab.phonepe.com:${CI_PROJECT_PATH}.git"

# Start from the latest master/develop state before calculating the release.
git checkout master && git reset --hard origin/master && git pull
git checkout develop && git reset --hard origin/develop && git pull

# Strip the SNAPSHOT suffix to derive the release version.
RELEASE_VERSION=$(mvn -U help:evaluate -Dexpression=project.version -q -DforceStdout | sed -e "s/-SNAPSHOT//g")

# Update all module POMs to the release version and commit the change.
mvn versions:set -DnewVersion="$RELEASE_VERSION" -DgenerateBackupPoms=false
mvn versions:commit
git add . && git commit -m "[CI] Updating poms with release version $RELEASE_VERSION"

# Merge the release-ready develop branch into master and deploy the release build.
git checkout master
git merge develop
mvn clean deploy

# Tag the release commit so the version can be tracked and reproduced.
git tag -a "$RELEASE_VERSION" -m "[CI] Created $RELEASE_VERSION"

# Rebase develop on top of the released master commit to keep history linear.
git checkout develop
git rebase -ff "$(git log master | head -1 | awk '{print $NF}')"

# Compute the next patch version, then restore SNAPSHOT for ongoing development.
mvn build-helper:parse-version versions:set -DnewVersion=\${parsedVersion.majorVersion}.\${parsedVersion.minorVersion}.\${parsedVersion.nextIncrementalVersion}-SNAPSHOT -DgenerateBackupPoms=false
NEXT_RELEASE_VERSION=$(mvn -U help:evaluate -Dexpression=project.version -q -DforceStdout | sed -e "s/-SNAPSHOT//g")
NEXT_SNAPSHOT_VERSION=$NEXT_RELEASE_VERSION-SNAPSHOT
mvn versions:set -DnewVersion="$NEXT_SNAPSHOT_VERSION" -DgenerateBackupPoms=false
mvn versions:commit

# Commit and push the updated development version, branches, and release tag.
git add . && git commit -m "[CI] Updating poms with next development version"
git push origin develop master
git push --tags origin
