package com.yinyue.space.ui;

import com.yinyue.space.entity.User;
import com.yinyue.space.proxy.ContentProxy;
import com.yinyue.space.proxy.DynamicProxy;
import com.yinyue.space.service.BookServiceImpl;
import com.yinyue.space.service.IContentService;
import com.yinyue.space.service.MusicServiceImpl;
import com.yinyue.space.util.AuditLogger;
import com.yinyue.space.util.DataManager;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * 主界面
 * 使用Java Swing制作
 * 展示代理模式的效果
 */
public class MainFrame extends JFrame {
    private User currentUser;
    private JList<String> bookList;
    private JList<String> musicList;
    private JTextArea contentArea;
    private JTextArea logArea;
    private JLabel userInfoLabel;
    private JButton switchUserButton;
    private JRadioButton staticProxyRadio;
    private JRadioButton dynamicProxyRadio;
    private ButtonGroup proxyGroup;
    
    public MainFrame() {
        initializeUI();
        // 默认使用普通用户
        switchUser("user001");
    }
    
    private void initializeUI() {
        setTitle("音阅空间：基于代理模式的多媒体内容分发与权限控制系统");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        // 创建主面板
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // 顶部：用户信息和切换按钮
        JPanel topPanel = createTopPanel();
        mainPanel.add(topPanel, BorderLayout.NORTH);
        
        // 中间：左侧资源列表 + 右侧内容显示
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        
        // 左侧：资源列表
        JPanel leftPanel = createLeftPanel();
        centerPanel.add(leftPanel, BorderLayout.WEST);
        
        // 右侧：内容显示区
        JPanel rightPanel = createRightPanel();
        centerPanel.add(rightPanel, BorderLayout.CENTER);
        
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        
        // 底部：审计日志
        JPanel bottomPanel = createBottomPanel();
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        
        add(mainPanel);
    }
    
    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 5));
        panel.setBorder(BorderFactory.createTitledBorder("用户控制区"));
        
        // 用户信息标签
        userInfoLabel = new JLabel();
        userInfoLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        panel.add(userInfoLabel, BorderLayout.CENTER);
        
        // 切换用户按钮
        JPanel buttonPanel = new JPanel(new FlowLayout());
        switchUserButton = new JButton("切换用户身份");
        switchUserButton.addActionListener(e -> switchUser());
        buttonPanel.add(switchUserButton);
        
        // 代理模式选择
        JLabel proxyLabel = new JLabel("代理模式：");
        staticProxyRadio = new JRadioButton("静态代理", true);
        dynamicProxyRadio = new JRadioButton("动态代理");
        proxyGroup = new ButtonGroup();
        proxyGroup.add(staticProxyRadio);
        proxyGroup.add(dynamicProxyRadio);
        
        buttonPanel.add(proxyLabel);
        buttonPanel.add(staticProxyRadio);
        buttonPanel.add(dynamicProxyRadio);
        
        panel.add(buttonPanel, BorderLayout.EAST);
        
        return panel;
    }
    
    private JPanel createLeftPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setPreferredSize(new Dimension(300, 0));
        
        // 书籍列表
        JPanel bookPanel = new JPanel(new BorderLayout());
        bookPanel.setBorder(BorderFactory.createTitledBorder("电子书列表"));
        String[] bookIds = DataManager.getAllBookIds();
        String[] bookTitles = new String[bookIds.length];
        for (int i = 0; i < bookIds.length; i++) {
            bookTitles[i] = DataManager.getBookTitle(bookIds[i]);
        }
        bookList = new JList<>(bookTitles);
        bookList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int index = bookList.getSelectedIndex();
                if (index >= 0) {
                    displayContent("书籍", bookIds[index]);
                }
            }
        });
        JScrollPane bookScroll = new JScrollPane(bookList);
        bookPanel.add(bookScroll, BorderLayout.CENTER);
        
        // 音乐列表
        JPanel musicPanel = new JPanel(new BorderLayout());
        musicPanel.setBorder(BorderFactory.createTitledBorder("音乐列表"));
        String[] musicIds = DataManager.getAllMusicIds();
        String[] musicTitles = new String[musicIds.length];
        for (int i = 0; i < musicIds.length; i++) {
            musicTitles[i] = DataManager.getMusicTitle(musicIds[i]);
        }
        musicList = new JList<>(musicTitles);
        musicList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        musicList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int index = musicList.getSelectedIndex();
                if (index >= 0) {
                    displayContent("音乐", musicIds[index]);
                }
            }
        });
        JScrollPane musicScroll = new JScrollPane(musicList);
        musicPanel.add(musicScroll, BorderLayout.CENTER);
        
        // 使用选项卡面板
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("电子书", bookPanel);
        tabbedPane.addTab("音乐", musicPanel);
        
        panel.add(tabbedPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createRightPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("内容显示区"));
        
        contentArea = new JTextArea();
        contentArea.setEditable(false);
        contentArea.setFont(new Font("微软雅黑", Font.PLAIN, 13));
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setText("请从左侧列表选择内容...");
        
        JScrollPane scrollPane = new JScrollPane(contentArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("审计日志"));
        panel.setPreferredSize(new Dimension(0, 200));
        
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 11));
        logArea.setBackground(new Color(240, 240, 240));
        
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        // 清空日志按钮
        JButton clearLogButton = new JButton("清空日志");
        clearLogButton.addActionListener(e -> {
            AuditLogger.clearLogs();
            updateLogArea();
        });
        panel.add(clearLogButton, BorderLayout.EAST);
        
        return panel;
    }
    
    private void switchUser() {
        if (currentUser == null || currentUser.getUserId().equals("user001")) {
            switchUser("user002"); // 切换到VIP
        } else {
            switchUser("user001"); // 切换到普通用户
        }
    }
    
    private void switchUser(String userId) {
        currentUser = DataManager.getUser(userId);
        if (currentUser != null) {
            currentUser.resetDailyQuota(); // 重置配额
            updateUserInfo();
            updateLogArea();
            contentArea.setText("用户已切换，请重新选择内容...");
        }
    }
    
    private void updateUserInfo() {
        if (currentUser != null) {
            String levelText = currentUser.isVip() ? "VIP用户" : "普通用户";
            String quotaText = currentUser.isVip() ? "无限制" : 
                String.format("%d/%d", currentUser.getUsedQuota(), currentUser.getDailyQuota());
            userInfoLabel.setText(String.format("当前用户：%s | 身份：%s | 配额：%s", 
                currentUser.getUsername(), levelText, quotaText));
            userInfoLabel.setForeground(currentUser.isVip() ? Color.BLUE : Color.BLACK);
        }
    }
    
    private void displayContent(String contentType, String contentId) {
        if (currentUser == null) {
            contentArea.setText("请先选择用户！");
            return;
        }
        
        IContentService.ContentResult result;
        
        // 根据选择的代理模式创建代理
        if (staticProxyRadio.isSelected()) {
            // 使用静态代理
            ContentProxy proxy = new ContentProxy(contentType);
            result = proxy.displayContentWithDelay(currentUser, contentId);
        } else {
            // 使用动态代理
            IContentService realService = "书籍".equals(contentType) ? 
                new BookServiceImpl() : new MusicServiceImpl();
            IContentService proxy = DynamicProxy.createProxy(realService, contentType);
            result = proxy.displayContent(currentUser, contentId);
        }
        
        // 显示结果
        StringBuilder displayText = new StringBuilder();
        displayText.append("════════════════════════════════════════\n");
        displayText.append("标题：").append(result.getTitle()).append("\n");
        displayText.append("内容ID：").append(result.getContentId()).append("\n");
        displayText.append("状态：").append(result.isFullContent() ? "完整内容" : "试读/试听内容").append("\n");
        displayText.append("提示：").append(result.getMessage()).append("\n");
        displayText.append("════════════════════════════════════════\n\n");
        displayText.append(result.getContent());
        
        contentArea.setText(displayText.toString());
        contentArea.setCaretPosition(0);
        
        // 更新用户信息（配额可能已变化）
        updateUserInfo();
        
        // 更新日志显示
        updateLogArea();
    }
    
    private void updateLogArea() {
        List<String> logs = AuditLogger.getAllLogs();
        StringBuilder logText = new StringBuilder();
        for (String log : logs) {
            logText.append(log).append("\n");
        }
        logArea.setText(logText.toString());
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}

