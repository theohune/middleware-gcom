package com.gcomproject.gui;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import com.gcomproject.core.MulticastType;
import com.gcomproject.core.OrderingType;
import com.gcomproject.core.data.Message;
import com.gcomproject.groupmanagement.GroupInfo;
import com.gcomproject.groupmanagement.Member;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class GComApplication extends Application {

    // --- Constants ---
    private static final int WINDOW_WIDTH = 1150;
    private static final int WINDOW_HEIGHT = 650;
    private static final int LEFT_SIDEBAR_WIDTH = 220;
    private static final int RIGHT_SIDEBAR_WIDTH = 240;
    private static final Insets STANDARD_PADDING = new Insets(10);
    private static final String DEFAULT_NS_IP = "127.0.0.1:9090";

    // UI Styling
    // Outer rounded borders for main panels
    private static final String ROUNDED_STYLE = "-fx-border-color: #555555; -fx-border-radius: 10; -fx-background-radius: 10; -fx-border-width: 1.5;";

    // Removes the default sharp inner borders
    private static final String NO_BORDER_STYLE = "-fx-border-width: 0; -fx-border-color: transparent; -fx-background-insets: 0;";

    // --- ViewModel ---
    private GComViewModel viewModel;

    // --- UI Elements ---
    private ListView<GroupInfo> groupList;
    private ListView<Member> memberList;
    private ListView<Message> chatHistory;
    private TextField messageInput;
    private String lastNamingServiceIpPort = DEFAULT_NS_IP;

    // --- Data Classes ---
    public static class StartupConfig {
        final String username;
        final int port;

        public StartupConfig(String username, int port) {
            this.username = username;
            this.port = port;
        }
    }

    public static class GroupConfig {
        final String nsIpPort;
        final String name;
        final MulticastType multicastType;
        final OrderingType orderingType;

        public GroupConfig(String nsIpPort, String name, MulticastType multicastType, OrderingType orderingType) {
            this.nsIpPort = nsIpPort;
            this.name = name;
            this.multicastType = multicastType;
            this.orderingType = orderingType;
        }
    }

    @Override
    public void start(Stage primaryStage) {
        Application.setUserAgentStylesheet(new atlantafx.base.theme.PrimerDark().getUserAgentStylesheet());

        Optional<StartupConfig> startupResult = showStartupDialog();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutdown hook triggered...");

            for (GroupInfo group : viewModel.getJoinedGroups()){
                viewModel.leaveGroup(group.getGroupId());

            }

        }));

        if (startupResult.isPresent()) {
            StartupConfig config = startupResult.get();
            try {
                viewModel = new GComViewModel(config.username, config.port);
                buildMainUI(primaryStage);
            } catch (Exception e) {
                showErrorAlert("Initialization Error", "Failed to initialize GComViewModel:\n" + e.getMessage());
                viewModel = null;
                handleExit();
            }
        } else {
            System.out.println("Startup cancelled. Exiting application.");
            handleExit();
        }
    }

    private void buildMainUI(Stage primaryStage) {
        if (viewModel == null) return;

        primaryStage.setTitle("GCom P2P Chat");

        BorderPane mainLayout = new BorderPane();
        mainLayout.setPadding(new Insets(10));

        HBox topBar = createTopBar();
        BorderPane.setMargin(topBar, new Insets(0, 0, 10, 0));
        mainLayout.setTop(topBar);

        VBox leftSidebar = createLeftSidebar();
        BorderPane.setMargin(leftSidebar, new Insets(0, 10, 0, 0));
        mainLayout.setLeft(leftSidebar);

        HBox centerContent = new HBox(10);

        VBox chatBox = createChatBox();
        HBox.setHgrow(chatBox, Priority.ALWAYS);

        HBox rightPanels = createRightPanels();

        centerContent.getChildren().addAll(chatBox, rightPanels);

        BorderPane centerArea = new BorderPane();
        centerArea.setCenter(centerContent);

        HBox bottomBar = createBottomBar();
        BorderPane.setMargin(bottomBar, new Insets(10, 0, 0, 0));
        centerArea.setBottom(bottomBar);

        mainLayout.setCenter(centerArea);

        Scene scene = new Scene(mainLayout, WINDOW_WIDTH, WINDOW_HEIGHT);
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(e -> {
            e.consume();
            handleExit();
        });
        primaryStage.show();
    }

    // UI Component Builders
    // ----------------------------------------------------------------------------

    private HBox createTopBar() {
        HBox topBar = new HBox(10);
        topBar.setPadding(STANDARD_PADDING);

        ToggleButton debugToggle = new ToggleButton("Enable Debug Mode");
        DebugViewModel debugViewModel = viewModel.getGcomDebug();

        debugToggle.selectedProperty().bindBidirectional(debugViewModel.isDebugModeProperty());
        debugToggle.textProperty().bind(
                debugViewModel.isDebugModeProperty().map(enabled -> enabled ? "Disable Debug Mode" : "Enable Debug Mode")
        );

        topBar.getChildren().add(debugToggle);
        return topBar;
    }

    private VBox createLeftSidebar() {
        VBox leftSidebar = new VBox(10);
        leftSidebar.setPadding(STANDARD_PADDING);
        leftSidebar.setPrefWidth(LEFT_SIDEBAR_WIDTH);
        leftSidebar.setStyle(ROUNDED_STYLE);

        Label groupsLabel = new Label("Groups");
        Separator groupsSeparator = new Separator();

        groupList = new ListView<>();
        groupList.setStyle(NO_BORDER_STYLE);
        VBox.setVgrow(groupList, Priority.ALWAYS);
        groupList.setItems(viewModel.getJoinedGroups());

        // Only show the Group Name
        groupList.setCellFactory(param -> new ListCell<>() {
            private final Tooltip idTooltip = new Tooltip();
            private final ContextMenu contextMenu = new ContextMenu();
            private final MenuItem copyIdItem = new MenuItem("Copy Group ID");

            {
                copyIdItem.setOnAction(e -> {
                    GroupInfo item = getItem();
                    if (item != null) {
                        ClipboardContent content = new ClipboardContent();
                        content.putString(item.getGroupId());
                        Clipboard.getSystemClipboard().setContent(content);
                    }
                });
                contextMenu.getItems().add(copyIdItem);
            }

            @Override
            protected void updateItem(GroupInfo item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setTooltip(null);
                    setContextMenu(null);
                } else {
                    setText(item.getGroupName());
                    idTooltip.setText("ID: " + item.getGroupId());
                    setTooltip(idTooltip);
                    setContextMenu(contextMenu);
                }
            }
        });

        groupList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                viewModel.selectGroup(newVal.getGroupId());
                viewModel.refreshMembers(newVal.getGroupId());
                fetchDebugSystemState();
            }
        });

        Button createGroupButton = new Button("Create");
        Button joinGroupButton = new Button("Join");
        Button leaveGroupButton = new Button("Leave");

        createGroupButton.setOnAction(e -> showCreateGroupDialog());
        joinGroupButton.setOnAction(e -> showJoinGroupDialog());
        leaveGroupButton.setOnAction(e -> handleLeaveGroup());

        Separator buttonsSeparator = new Separator();

        HBox groupActionButtons = new HBox(5, createGroupButton, joinGroupButton, leaveGroupButton);
        leftSidebar.getChildren().addAll(groupsLabel, groupsSeparator, groupList, buttonsSeparator, groupActionButtons);

        return leftSidebar;
    }

    private HBox createRightPanels() {
        DebugViewModel debugViewModel = viewModel.getGcomDebug();

        VBox rightSidebar = new VBox(10);
        rightSidebar.setPadding(STANDARD_PADDING);
        rightSidebar.setPrefWidth(RIGHT_SIDEBAR_WIDTH);
        rightSidebar.setStyle(ROUNDED_STYLE);

        Label membersLabel = new Label("Members");
        Separator membersSeparator = new Separator();

        memberList = new ListView<>();
        memberList.setStyle(NO_BORDER_STYLE);
        VBox.setVgrow(memberList, Priority.ALWAYS);
        memberList.setItems(viewModel.getCurrentGroupMembers());

        memberList.setCellFactory(param -> new ListCell<>() {
            private final ContextMenu contextMenu = new ContextMenu();
            private final MenuItem severMenuItem = new MenuItem("Sever Member");

            {
                severMenuItem.setOnAction(e -> {
                    Member selected = getItem();
                    if (selected != null && !viewModel.memberIsSelf(selected)) {
                        debugViewModel.severConnection(viewModel.getCurrentGroupID(), List.of(selected));
                        viewModel.refreshMembers(viewModel.getCurrentGroupID());
                    }
                });
                contextMenu.getItems().add(severMenuItem);
            }

            @Override
            protected void updateItem(Member item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setContextMenu(null);
                } else {
                    String prefix = viewModel.memberIsSelf(item) ? "(me) " : "";
                    setText(String.format("%s%s (%s)", prefix, item.getUsername(), item.getIp()));
                    setContextMenu(debugViewModel.isDebugMode() ? contextMenu : null);
                }
            }
        });

        rightSidebar.getChildren().addAll(membersLabel, membersSeparator, memberList);

        VBox debugStateBox = new VBox(5);
        debugStateBox.setPadding(STANDARD_PADDING);
        debugStateBox.setPrefWidth(400);
        debugStateBox.setStyle(ROUNDED_STYLE);

        Label debugStateLabel = new Label("System State (Debug)");
        Separator debugSeparator = new Separator();

        TextArea debugStateArea = new TextArea();
        debugStateArea.setStyle(NO_BORDER_STYLE);
        debugStateArea.setEditable(false);
        debugStateArea.setWrapText(true);
        debugStateArea.textProperty().bind(viewModel.debugStateTextProperty());
        VBox.setVgrow(debugStateArea, Priority.ALWAYS);

        debugStateBox.getChildren().addAll(debugStateLabel, debugSeparator, debugStateArea);

        // Hide completely if debug mode is off
        debugStateBox.visibleProperty().bind(debugViewModel.isDebugModeProperty());
        debugStateBox.managedProperty().bind(debugViewModel.isDebugModeProperty());

        return new HBox(10, rightSidebar, debugStateBox);
    }

    private VBox createChatBox() {
        DebugViewModel debugViewModel = viewModel.getGcomDebug();

        Label currentGroupLabel = new Label();
        currentGroupLabel.textProperty().bind(viewModel.currentGroupLabelProperty());
        Separator chatSeparator = new Separator();

        chatHistory = new ListView<>();
        chatHistory.setStyle(NO_BORDER_STYLE);
        VBox.setVgrow(chatHistory, Priority.ALWAYS);
        chatHistory.setItems(viewModel.getCurrentChatHistory());

        var timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

        chatHistory.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(Message msg, boolean empty) {
                super.updateItem(msg, empty);
                if (empty || msg == null) {
                    setText(null);
                    setGraphic(null);
                    setOnMouseClicked(null);
                } else {
                    String timeString = timeFormatter.format(msg.getTimestamp());
                    String sender = msg.getOriginalSender().getUsername();
                    String meSuffix = viewModel.memberIsSelf(msg.getOriginalSender()) ? " (me)" : "";

                    Label header = new Label(String.format("[%s] %s%s", timeString, sender, meSuffix));
                    header.setStyle("-fx-font-weight: bold;");

                    Label content = new Label(msg.getContent());
                    content.setWrapText(true);

                    setGraphic(new VBox(2, header, content));

                    setOnMouseClicked(e -> {
                        if (e.getClickCount() == 2 && debugViewModel.isDebugMode()) {
                            showInfoAlert(sender + "'s Message", debugViewModel.getMessageDebugInfo(msg));
                        }
                    });
                }
            }
        });

        VBox chatBox = new VBox(10);
        chatBox.setPadding(STANDARD_PADDING);
        chatBox.setStyle(ROUNDED_STYLE);
        chatBox.getChildren().addAll(currentGroupLabel, chatSeparator, chatHistory);

        return chatBox;
    }

    private HBox createBottomBar() {
        HBox bottomBar = new HBox(10);
        bottomBar.setPadding(STANDARD_PADDING);
        bottomBar.setStyle(ROUNDED_STYLE);

        messageInput = new TextField();
        messageInput.setStyle(NO_BORDER_STYLE);
        messageInput.setPromptText("Your message...");
        HBox.setHgrow(messageInput, Priority.ALWAYS);

        DebugViewModel debugViewModel = viewModel.getGcomDebug();

        TextField delayInput = new TextField();
        delayInput.setPromptText("Delay (ms)");
        delayInput.setPrefWidth(100);
        delayInput.visibleProperty().bind(debugViewModel.isDebugModeProperty());
        delayInput.managedProperty().bind(debugViewModel.isDebugModeProperty());

        TextField delayUserInput = new TextField();
        delayUserInput.setPromptText("Username...");
        delayUserInput.setPrefWidth(120);
        delayUserInput.visibleProperty().bind(debugViewModel.isDebugModeProperty());
        delayUserInput.managedProperty().bind(debugViewModel.isDebugModeProperty());

        Button sendButton = new Button("Send");

        Runnable sendMessageAction = () -> {
            String content = messageInput.getText();
            if (content == null || content.trim().isEmpty()) return;

            if (debugViewModel.isDebugMode() && !delayInput.getText().isEmpty() && !delayUserInput.getText().isEmpty()) {
                try {
                    int delayMs = Integer.parseInt(delayInput.getText().trim());
                    String delayUser = delayUserInput.getText().trim();
                    debugViewModel.sendMessageWithUserDelay(viewModel.getCurrentGroupID(), content, delayUser, delayMs);
                    System.out.printf("[DEBUG] Sent message with %dms delay to %s%n", delayMs, delayUser);
                } catch (NumberFormatException ex) {
                    showErrorAlert("Input Error", "Delay must be a valid integer.");
                }
            } else {
                try {
                    viewModel.sendMessage(content);
                }
                catch (Exception ex) {
                    showErrorAlert("Failed to send message", ex.getMessage());
                }
            }
            messageInput.clear();
            fetchDebugSystemState();
        };

        sendButton.setOnAction(e -> sendMessageAction.run());
        messageInput.setOnAction(e -> sendMessageAction.run());

        Button resetCounterButton = new Button("Reset Counter");
        resetCounterButton.setOnAction(e -> {
            debugViewModel.resetMessageCounter();
            fetchDebugSystemState();
        });

        resetCounterButton.visibleProperty().bind(debugViewModel.isDebugModeProperty());
        resetCounterButton.managedProperty().bind(debugViewModel.isDebugModeProperty());



        bottomBar.getChildren().addAll(messageInput, delayInput, delayUserInput, sendButton,resetCounterButton);
        return bottomBar;
    }

    // --- Dialogs & Alerts ---

    private Optional<StartupConfig> showStartupDialog() {
        Dialog<StartupConfig> dialog = new Dialog<>();
        dialog.setTitle("Welcome to GCom P2P Chat");
        dialog.setHeaderText("Enter your credentials:");

        ButtonType connectButtonType = new ButtonType("Connect", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(connectButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 100, 10, 10));

        TextField usernameField = new TextField("User" + (int)(Math.random() * 1000));
        usernameField.setPromptText("Username...");
        TextField portField = new TextField("8080");
        portField.setPromptText("Port...");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(usernameField, 1, 0);
        grid.add(new Label("Local Port:"), 0, 1);
        grid.add(portField, 1, 1);

        dialog.getDialogPane().setContent(grid);
        Platform.runLater(usernameField::requestFocus);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == connectButtonType) {
                try {
                    String user = usernameField.getText().trim();
                    int port = Integer.parseInt(portField.getText().trim());
                    if (!user.isEmpty()) return new StartupConfig(user, port);
                } catch (NumberFormatException e) {
                    showErrorAlert("Invalid Input", "Port must be a valid number.");
                }
            }
            return null;
        });

        return dialog.showAndWait();
    }

    private void showCreateGroupDialog() {
        Dialog<GroupConfig> dialog = new Dialog<>();
        dialog.setTitle("Create New Group");
        dialog.setHeaderText("Set up your new group:");

        ButtonType createButtonType = new ButtonType("Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nsIpPortField = new TextField(lastNamingServiceIpPort);
        TextField nameField = new TextField();
        nameField.setPromptText("Group Name");

        ComboBox<MulticastType> multicastCombo = new ComboBox<>(javafx.collections.FXCollections.observableArrayList(MulticastType.values()));
        multicastCombo.setValue(MulticastType.BASIC);

        ComboBox<OrderingType> orderingCombo = new ComboBox<>(javafx.collections.FXCollections.observableArrayList(OrderingType.values()));
        orderingCombo.setValue(OrderingType.UNORDERED);

        grid.add(new Label("Naming Service IP:Port:"), 0, 0);
        grid.add(nsIpPortField, 1, 0);
        grid.add(new Label("Group Name:"), 0, 1);
        grid.add(nameField, 1, 1);
        grid.add(new Label("Multicast Type:"), 0, 2);
        grid.add(multicastCombo, 1, 2);
        grid.add(new Label("Ordering Type:"), 0, 3);
        grid.add(orderingCombo, 1, 3);

        dialog.getDialogPane().setContent(grid);
        Platform.runLater(nameField::requestFocus);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == createButtonType && !nameField.getText().trim().isEmpty()){
                lastNamingServiceIpPort = nsIpPortField.getText().trim();
                return new GroupConfig(lastNamingServiceIpPort, nameField.getText().trim(), multicastCombo.getValue(), orderingCombo.getValue());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(config -> {
            try {
                viewModel.createGroup(config.nsIpPort, config.name, config.multicastType, config.orderingType);
                fetchDebugSystemState();
            }
            catch (Exception e) {
                showErrorAlert("Error creating group", e.getMessage());
            }
        });
    }

    private void showJoinGroupDialog() {
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Join Group");
        dialog.setHeaderText("Enter Naming Service and Group ID:");

        ButtonType joinButtonType = new ButtonType("Join", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(joinButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nsField = new TextField(lastNamingServiceIpPort);
        TextField groupIdField = new TextField();
        groupIdField.setPromptText("Group ID...");
        TextField clientIpPortField = new TextField();
        clientIpPortField.setPromptText("E.g. 127.0.0.1:8080");

        grid.add(new Label("Naming Service:"), 0, 0);
        grid.add(nsField, 1, 0);
        grid.add(new Label("Group ID:"), 0, 1);
        grid.add(groupIdField, 1, 1);
        grid.add(new Label("Client IP:Port:"), 0, 2);
        grid.add(clientIpPortField, 1, 2);

        dialog.getDialogPane().setContent(grid);
        Platform.runLater(groupIdField::requestFocus);

        nsField.disableProperty().bind(clientIpPortField.textProperty().isNotEmpty());
        clientIpPortField.disableProperty().bind(nsField.textProperty().isNotEmpty());

        Button joinButton = (Button) dialog.getDialogPane().lookupButton(joinButtonType);
        joinButton.disableProperty().bind(
                groupIdField.textProperty().isEmpty()
                        .or(nsField.textProperty().isEmpty().and(clientIpPortField.textProperty().isEmpty()))
        );

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == joinButtonType && !groupIdField.getText().trim().isEmpty()) {
                String ns = nsField.getText().trim();
                if (!ns.isEmpty()) lastNamingServiceIpPort = ns;

                return new String[]{ ns, groupIdField.getText().trim(), clientIpPortField.getText().trim() };
            }
            return null;
        });

        try {
            dialog.showAndWait().ifPresent(data -> viewModel.joinGroup(data[0], data[1], data[2]));
            fetchDebugSystemState();
        }
        catch (Exception e) {
            showErrorAlert("Error joining group", e.getMessage());
        }
    }

    private void handleLeaveGroup() {
        GroupInfo selectedGroup = groupList.getSelectionModel().getSelectedItem();
        if (selectedGroup == null || selectedGroup.getGroupId().trim().isEmpty()) {
            showErrorAlert("No Group Selected", "Please select a group from the list before leaving.");
            return;
        }
        try {
            viewModel.leaveGroup(selectedGroup.getGroupId());
            fetchDebugSystemState();
        }
        catch (Exception e) {
            showErrorAlert("Error leaving group", e.getMessage());
        }
    }

    private void handleExit() {
        Platform.exit();
        System.exit(0);
    }

    // Alert Helpers
    // --------------------------------------------------------------------------------

    private void showInfoAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(title);

        TextArea textArea = new TextArea(content);
        textArea.setPrefHeight(300);
        textArea.setEditable(false);
        textArea.setWrapText(true);
        alert.getDialogPane().setContent(textArea);

        alert.show();
    }

    private void showErrorAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(title);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void fetchDebugSystemState() {
        DebugViewModel debugViewModel = viewModel.getGcomDebug();
        if (debugViewModel != null && debugViewModel.isDebugMode()) {
            viewModel.refreshState();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}