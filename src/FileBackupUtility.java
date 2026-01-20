import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class FileBackupUtility extends JFrame {
    private JTextField sourceField;
    private JTextField destField;
    private JTextArea logArea;
    private JButton backupButton;
    private JButton selectSourceButton;
    private JButton selectDestButton;
    private JCheckBox incrementalCheckbox;
    private File manifestFile;
    private Map<String, String> fileHashes = new HashMap<>();

    public FileBackupUtility() {
        setTitle("File Backup Utility");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 500);
        setLocationRelativeTo(null);

        initComponents();
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        // Top panel for source and destination selection
        JPanel topPanel = new JPanel(new GridLayout(3, 1, 5, 5));

        // Source folder
        JPanel sourcePanel = new JPanel(new BorderLayout(5, 5));
        sourcePanel.add(new JLabel("Source Folder:"), BorderLayout.WEST);
        sourceField = new JTextField();
        sourceField.setEditable(false);
        sourcePanel.add(sourceField, BorderLayout.CENTER);
        selectSourceButton = new JButton("Browse...");
        selectSourceButton.addActionListener(e -> selectFolder(sourceField, "Select Source Folder"));
        sourcePanel.add(selectSourceButton, BorderLayout.EAST);
        topPanel.add(sourcePanel);

        // Destination folder
        JPanel destPanel = new JPanel(new BorderLayout(5, 5));
        destPanel.add(new JLabel("Backup Folder:"), BorderLayout.WEST);
        destField = new JTextField();
        destField.setEditable(false);
        destPanel.add(destField, BorderLayout.CENTER);
        selectDestButton = new JButton("Browse...");
        selectDestButton.addActionListener(e -> selectFolder(destField, "Select Backup Folder"));
        destPanel.add(selectDestButton, BorderLayout.EAST);
        topPanel.add(destPanel);

        // Options panel
        JPanel optionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        incrementalCheckbox = new JCheckBox("Incremental Backup (only changed files)", true);
        optionsPanel.add(incrementalCheckbox);
        backupButton = new JButton("Start Backup");
        backupButton.addActionListener(e -> performBackup());
        optionsPanel.add(backupButton);
        topPanel.add(optionsPanel);

        mainPanel.add(topPanel, BorderLayout.NORTH);

        // Log area
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Backup Log"));
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private void selectFolder(JTextField field, String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle(title);

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            field.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void performBackup() {
        String sourcePath = sourceField.getText();
        String destPath = destField.getText();

        if (sourcePath.isEmpty() || destPath.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select both source and backup folders.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        File sourceDir = new File(sourcePath);
        File destDir = new File(destPath);

        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            JOptionPane.showMessageDialog(this, "Source folder does not exist.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        backupButton.setEnabled(false);
        logArea.setText("");
        log("=== Backup Started ===");
        log("Source: " + sourcePath);
        log("Destination: " + destPath);
        log("Incremental: " + incrementalCheckbox.isSelected());
        log("");

        new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() throws Exception {
                // Create timestamped backup folder
                String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
                File backupFolder = new File(destDir, "backup_" + timestamp);
                backupFolder.mkdirs();

                manifestFile = new File(destDir, ".backup_manifest");
                if (incrementalCheckbox.isSelected() && manifestFile.exists()) {
                    loadManifest();
                }

                copyDirectory(sourceDir, backupFolder);

                if (incrementalCheckbox.isSelected()) {
                    saveManifest();
                }

                return null;
            }

            @Override
            protected void process(List<String> chunks) {
                for (String msg : chunks) {
                    logArea.append(msg + "\n");
                }
                logArea.setCaretPosition(logArea.getDocument().getLength());
            }

            @Override
            protected void done() {
                try {
                    get();
                    publish("", "=== Backup Completed Successfully ===");
                } catch (Exception ex) {
                    publish("", "ERROR: " + ex.getMessage());
                    ex.printStackTrace();
                }
                backupButton.setEnabled(true);
            }

            private void copyDirectory(File src, File dest) throws IOException {
                if (!dest.exists()) {
                    dest.mkdirs();
                }

                File[] files = src.listFiles();
                if (files == null) return;

                for (File file : files) {
                    File destFile = new File(dest, file.getName());

                    if (file.isDirectory()) {
                        copyDirectory(file, destFile);
                    } else {
                        String relativePath = getRelativePath(sourceDir, file);
                        String currentHash = calculateFileHash(file);

                        boolean shouldCopy = true;
                        if (incrementalCheckbox.isSelected()) {
                            String previousHash = fileHashes.get(relativePath);
                            if (currentHash.equals(previousHash)) {
                                shouldCopy = false;
                                publish("SKIPPED (unchanged): " + relativePath);
                            }
                        }

                        if (shouldCopy) {
                            Files.copy(file.toPath(), destFile.toPath(),
                                    StandardCopyOption.REPLACE_EXISTING);
                            fileHashes.put(relativePath, currentHash);
                            publish("COPIED: " + relativePath + " (" + formatSize(file.length()) + ")");
                        }
                    }
                }
            }
        }.execute();
    }

    private String getRelativePath(File base, File file) {
        return base.toPath().relativize(file.toPath()).toString();
    }

    private String calculateFileHash(File file) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            try (InputStream fis = new FileInputStream(file)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    md.update(buffer, 0, bytesRead);
                }
            }
            byte[] hash = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private void loadManifest() {
        try (BufferedReader reader = new BufferedReader(new FileReader(manifestFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|");
                if (parts.length == 2) {
                    fileHashes.put(parts[0], parts[1]);
                }
            }
            log("Loaded manifest with " + fileHashes.size() + " file entries");
        } catch (IOException e) {
            log("No previous manifest found, performing full backup");
        }
    }

    private void saveManifest() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(manifestFile))) {
            for (Map.Entry<String, String> entry : fileHashes.entrySet()) {
                writer.println(entry.getKey() + "|" + entry.getValue());
            }
            log("Saved manifest with " + fileHashes.size() + " file entries");
        } catch (IOException e) {
            log("Warning: Could not save manifest");
        }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.2f KB", bytes / 1024.0);
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }

    private void log(String message) {
        logArea.append(message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new FileBackupUtility().setVisible(true);
        });
    }
}