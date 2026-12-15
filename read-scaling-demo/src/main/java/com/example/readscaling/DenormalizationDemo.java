package com.example.readscaling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DenormalizationDemo {
    private DenormalizationDemo() {}

    public static void run() {
        System.out.println("\n=== Layer 4: Denormalization and feed fan-out ===");
        PostTable postTable = new PostTable();
        postTable.createPost(1, "user-1", "A quiet day", "Mina", 1_000);
        postTable.incrementLikes(1);
        System.out.printf("Denormalized post view: author=%s, likes=%d (read without joining users/counting likes).%n",
            postTable.read(1).authorName(), postTable.read(1).likeCount());

        FeedStore feeds = new FeedStore();
        feeds.publish("normal-user", "post-101", List.of("follower-a", "follower-b"), false);
        feeds.publish("celebrity", "post-900", List.of("follower-a", "follower-b"), true);
        System.out.println("Normal post: pushed to follower timelines on write.");
        System.out.println("Celebrity post: merged during read instead of pushing to millions of followers.");
        System.out.println("follower-a timeline: " + feeds.read("follower-a", List.of("celebrity")));
    }

    public static final class PostTable {
        private final Map<Long, PostView> posts = new HashMap<>();

        public void createPost(long id, String authorId, String text, String authorName, long likeCount) {
            posts.put(id, new PostView(id, authorId, text, authorName, likeCount));
        }

        public void incrementLikes(long id) {
            PostView post = posts.get(id);
            posts.put(id, new PostView(post.id(), post.authorId(), post.text(), post.authorName(),
                post.likeCount() + 1));
        }

        public PostView read(long id) {
            return posts.get(id);
        }
    }

    public static final class FeedStore {
        private final Map<String, List<String>> pushedTimeline = new HashMap<>();
        private final Map<String, List<String>> authorPosts = new HashMap<>();

        public void publish(String author, String postId, List<String> followers, boolean celebrity) {
            authorPosts.computeIfAbsent(author, ignored -> new ArrayList<>()).add(postId);
            if (!celebrity) {
                for (String follower : followers) {
                    pushedTimeline.computeIfAbsent(follower, ignored -> new ArrayList<>()).add(postId);
                }
            }
        }

        public List<String> read(String user, List<String> followedCelebrities) {
            List<String> result = new ArrayList<>(pushedTimeline.getOrDefault(user, List.of()));
            for (String celebrity : followedCelebrities) {
                result.addAll(authorPosts.getOrDefault(celebrity, List.of()));
            }
            return List.copyOf(result);
        }
    }

    public record PostView(long id, String authorId, String text, String authorName, long likeCount) {}
}
