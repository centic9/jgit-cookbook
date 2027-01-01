package org.dstadler.jgit;

import org.dstadler.jgit.helper.CookbookHelper;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectLoader;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevWalk;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests which show issues with JGit that we reported upstream.
 */
public class JGitBugTest {
    @Test
    public void testRevWalkDisposeClosesReader() throws IOException, GitAPIException {
        try (Repository repo = CookbookHelper.openJGitCookbookRepository()) {
            // print out all refs to debug test-failures in GitHub Actions
            printRefs(repo);

            try (ObjectReader reader = repo.newObjectReader()) {
                assertNotNull(reader, "Need to get back an ObjectReader");
                try (RevWalk walk = new RevWalk(reader)) {
                    walk.dispose();

                    Ref head = checkForPullRequestBranch(repo);

                    assertNotNull(head, "Need to find head on master-branch");

                    ObjectLoader loader = reader.open(head.getObjectId());
                    assertNotNull(loader);
                }
            }
        }
    }

    private static Ref checkForPullRequestBranch(Repository repo) throws IOException, GitAPIException {
        Ref head = repo.exactRef("refs/heads/master");
        System.out.println("Found head: " + head + " and HEAD: " + repo.exactRef("HEAD") +
                " and branch " + repo.getBranch());

        // when CI runs for a PR via GitHub Actions, the current branch is not master
        assumeNotPullRequest(repo, head);

        return head;
    }

    public static void assumeNotPullRequest(Repository repo, Object head) throws IOException, GitAPIException {
        // check if current ref equals one of the branches
        boolean foundPRBranch = false;
        try (Git git = new Git(repo)) {
            Collection<Ref> refs = git.lsRemote().call();
            for (Ref ref : refs) {
                if (repo.getBranch().equals(ObjectId.toString(ref.getObjectId()))
                    && ref.getName().startsWith("pull/")) {
                    System.out.println("Found PR-branch: " + ref);
                    foundPRBranch = true;
                }
            }
        }

        if (repo.getBranch().startsWith("pull/") ||
                repo.getBranch().equals("HEAD") ||
                foundPRBranch) {
            Assumptions.assumeTrue(head != null,
                    "Need to find head on master-branch, this fails in GitHub, having HEAD: " +
                repo.exactRef("HEAD"));
        }
    }

    private static void printRefs(Repository repo) throws GitAPIException {
        // all refs
        try (Git git = new Git(repo)) {
            Collection<Ref> refs = git.lsRemote().call();
            for (Ref ref : refs) {
                System.out.println("Ref: " + ref);
            }

            // heads only
            refs = git.lsRemote().setHeads(true).call();
            for (Ref ref : refs) {
                System.out.println("Head: " + ref);
            }

            // tags only
            refs = git.lsRemote().setTags(true).call();
            for (Ref ref : refs) {
                System.out.println("Remote tag: " + ref);
            }
        }
    }
}
