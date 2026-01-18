import java.util.*;

// Class to represent a code snippet
class CodeSnippet {
    private static int nextId = 1;
    private int id;
    private String title;
    private String code;
    private String language;
    private Set<String> tags;
    private Date createdAt;

    public CodeSnippet(String title, String code, String language) {
        this.id = nextId++;
        this.title = title;
        this.code = code;
        this.language = language;
        this.tags = new HashSet<>();
        this.createdAt = new Date();
    }

    public void addTag(String tag) {
        tags.add(tag.toLowerCase());
    }

    public void addTags(String... tags) {
        for (String tag : tags) {
            addTag(tag);
        }
    }

    public boolean hasTag(String tag) {
        return tags.contains(tag.toLowerCase());
    }

    public boolean containsKeyword(String keyword) {
        String lowerKeyword = keyword.toLowerCase();
        return title.toLowerCase().contains(lowerKeyword) ||
                code.toLowerCase().contains(lowerKeyword) ||
                language.toLowerCase().contains(lowerKeyword);
    }

    @Override
    public String toString() {
        return String.format("ID: %d | %s [%s]\nTags: %s\n%s\n%s",
                id, title, language, tags, "-".repeat(50), code);
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getLanguage() { return language; }
    public Set<String> getTags() { return new HashSet<>(tags); }
}

// Main manager class
class SnippetManager {
    private List<CodeSnippet> snippets;
    private Map<String, List<CodeSnippet>> tagIndex;

    public SnippetManager() {
        snippets = new ArrayList<>();
        tagIndex = new HashMap<>();
    }

    public void addSnippet(String title, String code, String language, String... tags) {
        CodeSnippet snippet = new CodeSnippet(title, code, language);
        snippet.addTags(tags);
        snippets.add(snippet);

        // Update tag index
        for (String tag : tags) {
            String lowerTag = tag.toLowerCase();
            tagIndex.computeIfAbsent(lowerTag, k -> new ArrayList<>()).add(snippet);
        }

        System.out.println("✓ Snippet added successfully! (ID: " + snippet.getId() + ")");
    }

    public List<CodeSnippet> searchByKeyword(String keyword) {
        List<CodeSnippet> results = new ArrayList<>();
        for (CodeSnippet snippet : snippets) {
            if (snippet.containsKeyword(keyword)) {
                results.add(snippet);
            }
        }
        return results;
    }

    public List<CodeSnippet> searchByTag(String tag) {
        return tagIndex.getOrDefault(tag.toLowerCase(), new ArrayList<>());
    }

    public List<CodeSnippet> searchByLanguage(String language) {
        List<CodeSnippet> results = new ArrayList<>();
        for (CodeSnippet snippet : snippets) {
            if (snippet.getLanguage().equalsIgnoreCase(language)) {
                results.add(snippet);
            }
        }
        return results;
    }

    public void listAllSnippets() {
        if (snippets.isEmpty()) {
            System.out.println("No snippets saved yet.");
            return;
        }

        System.out.println("\n=== All Snippets ===");
        for (CodeSnippet snippet : snippets) {
            System.out.println("\n" + snippet);
        }
    }

    public void displaySearchResults(List<CodeSnippet> results, String searchType) {
        if (results.isEmpty()) {
            System.out.println("No snippets found for: " + searchType);
            return;
        }

        System.out.println("\n=== Found " + results.size() + " snippet(s) ===");
        for (CodeSnippet snippet : results) {
            System.out.println("\n" + snippet);
        }
    }

    public int getSnippetCount() {
        return snippets.size();
    }
}

// Main application
public class CodeSnippetManagerApp {
    private static SnippetManager manager = new SnippetManager();
    private static Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        // Add some sample snippets
        addSampleSnippets();

        while (true) {
            displayMenu();
            int choice = getChoice();

            switch (choice) {
                case 1 -> addNewSnippet();
                case 2 -> searchSnippets();
                case 3 -> manager.listAllSnippets();
                case 4 -> {
                    System.out.println("\nThank you for using Code Snippet Manager!");
                    return;
                }
                default -> System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    private static void displayMenu() {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("📝 CODE SNIPPET MANAGER");
        System.out.println("=".repeat(50));
        System.out.println("1. Add New Snippet");
        System.out.println("2. Search Snippets");
        System.out.println("3. List All Snippets");
        System.out.println("4. Exit");
        System.out.println("Total snippets: " + manager.getSnippetCount());
        System.out.print("\nEnter your choice: ");
    }

    private static int getChoice() {
        try {
            return Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void addNewSnippet() {
        System.out.println("\n--- Add New Snippet ---");

        System.out.print("Title: ");
        String title = scanner.nextLine();

        System.out.print("Language: ");
        String language = scanner.nextLine();

        System.out.println("Code (type 'END' on a new line when done):");
        StringBuilder code = new StringBuilder();
        String line;
        while (!(line = scanner.nextLine()).equals("END")) {
            code.append(line).append("\n");
        }

        System.out.print("Tags (comma-separated): ");
        String tagsInput = scanner.nextLine();
        String[] tags = tagsInput.split(",");
        for (int i = 0; i < tags.length; i++) {
            tags[i] = tags[i].trim();
        }

        manager.addSnippet(title, code.toString(), language, tags);
    }

    private static void searchSnippets() {
        System.out.println("\n--- Search Snippets ---");
        System.out.println("1. Search by Keyword");
        System.out.println("2. Search by Tag");
        System.out.println("3. Search by Language");
        System.out.print("Choose search type: ");

        int searchChoice = getChoice();

        switch (searchChoice) {
            case 1 -> {
                System.out.print("Enter keyword: ");
                String keyword = scanner.nextLine();
                List<CodeSnippet> results = manager.searchByKeyword(keyword);
                manager.displaySearchResults(results, "keyword '" + keyword + "'");
            }
            case 2 -> {
                System.out.print("Enter tag: ");
                String tag = scanner.nextLine();
                List<CodeSnippet> results = manager.searchByTag(tag);
                manager.displaySearchResults(results, "tag '" + tag + "'");
            }
            case 3 -> {
                System.out.print("Enter language: ");
                String language = scanner.nextLine();
                List<CodeSnippet> results = manager.searchByLanguage(language);
                manager.displaySearchResults(results, "language '" + language + "'");
            }
            default -> System.out.println("Invalid search type.");
        }
    }

    private static void addSampleSnippets() {
        manager.addSnippet(
                "Hello World",
                "public class HelloWorld {\n    public static void main(String[] args) {\n        System.out.println(\"Hello, World!\");\n    }\n}",
                "Java",
                "beginner", "basics", "tutorial"
        );

        manager.addSnippet(
                "Fibonacci Sequence",
                "def fibonacci(n):\n    if n <= 1:\n        return n\n    return fibonacci(n-1) + fibonacci(n-2)",
                "Python",
                "algorithm", "recursion", "math"
        );

        manager.addSnippet(
                "Array Sum",
                "const sum = arr => arr.reduce((a, b) => a + b, 0);",
                "JavaScript",
                "array", "functional", "es6"
        );
    }
}