package com.yinyue.space.ui;

import com.yinyue.space.entity.User;
import com.yinyue.space.proxy.CacheProxy;
import com.yinyue.space.proxy.ContentProxy;
import com.yinyue.space.proxy.DynamicProxy;
import com.yinyue.space.service.BookServiceImpl;
import com.yinyue.space.service.IContentService;
import com.yinyue.space.service.MusicServiceImpl;
import com.yinyue.space.util.AuditLogger;
import com.yinyue.space.util.DataManager;
import com.yinyue.space.util.ProxyMonitor;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.List;

/**
 * 增强版主界面
 * 突出展示代理模式的作用和效果
 */
public class EnhancedMainFrame extends JFrame {
    private User currentUser;
    private JList<String> bookList;
    private JList<String> musicList;
    private JTextArea contentArea;
    private JTextArea logArea;
    private JTextArea proxyFlowArea;
    private JTextArea statsArea;
    private JLabel userInfoLabel;
    private JButton switchUserButton;
    private JRadioButton staticProxyRadio;
    private JRadioButton dynamicProxyRadio;
    private JRadioButton cacheProxyRadio;
    private ButtonGroup proxyGroup;
    private CacheProxy cacheProxy;
    
    public EnhancedMainFrame() {
        initializeUI();
        switchUser("user001");
    }
    
    private void initializeUI() {
        setTitle("音阅空间：基于代理模式的多媒体内容分发与权限控制系统 - 增强版");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1400, 900);
        setLocationRelativeTo(null);
        
        // 设置更美观的样式
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // 创建主面板
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainPanel.setBackground(new Color(245, 245, 250));
        
        // 顶部：用户信息和控制
        JPanel topPanel = createTopPanel();
        mainPanel.add(topPanel, BorderLayout.NORTH);
        
        // 中间：左侧资源列表 + 中间内容显示 + 右侧统计和流程
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        
        // 左侧：资源列表
        JPanel leftPanel = createLeftPanel();
        centerPanel.add(leftPanel, BorderLayout.WEST);
        
        // 中间：内容显示区
        JPanel centerContentPanel = createCenterContentPanel();
        centerPanel.add(centerContentPanel, BorderLayout.CENTER);
        
        // 右侧：统计和代理流程
        JPanel rightPanel = createRightPanel();
        centerPanel.add(rightPanel, BorderLayout.EAST);
        
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        
        // 底部：审计日志
        JPanel bottomPanel = createBottomPanel();
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        
        add(mainPanel);
    }
    
    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 5));
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(100, 150, 200), 2),
            "用户控制区", TitledBorder.LEFT, TitledBorder.TOP,
            new Font("微软雅黑", Font.BOLD, 12), new Color(50, 100, 150)));
        panel.setBackground(Color.WHITE);
        
        // 用户信息标签
        userInfoLabel = new JLabel();
        userInfoLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        userInfoLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        panel.add(userInfoLabel, BorderLayout.CENTER);
        
        // 控制按钮面板
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        controlPanel.setBackground(Color.WHITE);
        
        switchUserButton = new JButton("🔄 切换用户身份");
        switchUserButton.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        switchUserButton.setPreferredSize(new Dimension(140, 30));
        switchUserButton.addActionListener(e -> switchUser());
        controlPanel.add(switchUserButton);
        
        // 代理模式选择
        JLabel proxyLabel = new JLabel("代理模式：");
        proxyLabel.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        controlPanel.add(proxyLabel);
        
        staticProxyRadio = new JRadioButton("静态代理", true);
        dynamicProxyRadio = new JRadioButton("动态代理");
        cacheProxyRadio = new JRadioButton("缓存代理");
        
        staticProxyRadio.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        dynamicProxyRadio.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        cacheProxyRadio.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        
        proxyGroup = new ButtonGroup();
        proxyGroup.add(staticProxyRadio);
        proxyGroup.add(dynamicProxyRadio);
        proxyGroup.add(cacheProxyRadio);
        
        controlPanel.add(staticProxyRadio);
        controlPanel.add(dynamicProxyRadio);
        controlPanel.add(cacheProxyRadio);
        
        // 清空缓存按钮
        JButton clearCacheButton = new JButton("🗑️ 清空缓存");
        clearCacheButton.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        clearCacheButton.setPreferredSize(new Dimension(100, 30));
        clearCacheButton.addActionListener(e -> {
            if (cacheProxy != null) {
                cacheProxy.clearCache();
                updateStatsArea();
                JOptionPane.showMessageDialog(this, "缓存已清空！", "提示", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "当前未使用缓存代理！", "提示", JOptionPane.WARNING_MESSAGE);
            }
        });
        controlPanel.add(clearCacheButton);
        
        panel.add(controlPanel, BorderLayout.EAST);
        
        return panel;
    }
    
    private JPanel createLeftPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setPreferredSize(new Dimension(280, 0));
        panel.setBackground(Color.WHITE);
        
        // 书籍列表
        JPanel bookPanel = new JPanel(new BorderLayout());
        bookPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(70, 130, 180), 1),
            "📚 电子书列表", TitledBorder.LEFT, TitledBorder.TOP,
            new Font("微软雅黑", Font.BOLD, 11), new Color(70, 130, 180)));
        bookPanel.setBackground(Color.WHITE);
        
        String[] bookIds = DataManager.getAllBookIds();
        String[] bookTitles = new String[bookIds.length];
        for (int i = 0; i < bookIds.length; i++) {
            bookTitles[i] = DataManager.getBookTitle(bookIds[i]);
        }
        bookList = new JList<>(bookTitles);
        bookList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookList.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        bookList.setBackground(new Color(250, 250, 255));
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
        musicPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(220, 20, 60), 1),
            "🎵 音乐列表", TitledBorder.LEFT, TitledBorder.TOP,
            new Font("微软雅黑", Font.BOLD, 11), new Color(220, 20, 60)));
        musicPanel.setBackground(Color.WHITE);
        
        String[] musicIds = DataManager.getAllMusicIds();
        String[] musicTitles = new String[musicIds.length];
        for (int i = 0; i < musicIds.length; i++) {
            musicTitles[i] = DataManager.getMusicTitle(musicIds[i]);
        }
        musicList = new JList<>(musicTitles);
        musicList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        musicList.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        musicList.setBackground(new Color(255, 250, 250));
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
        tabbedPane.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        tabbedPane.addTab("📚 电子书", bookPanel);
        tabbedPane.addTab("🎵 音乐", musicPanel);
        
        panel.add(tabbedPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createCenterContentPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(50, 150, 50), 2),
            "📄 内容显示区", TitledBorder.LEFT, TitledBorder.TOP,
            new Font("微软雅黑", Font.BOLD, 12), new Color(50, 150, 50)));
        panel.setBackground(Color.WHITE);
        
        contentArea = new JTextArea();
        contentArea.setEditable(false);
        contentArea.setFont(new Font("微软雅黑", Font.PLAIN, 13));
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setBackground(new Color(255, 255, 250));
        contentArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        contentArea.setText("请从左侧列表选择内容...\n\n💡 提示：\n" +
            "• 普通用户：试读/试听限制内容\n" +
            "• VIP用户：完整内容，无限制访问\n" +
            "• 代理层会自动进行权限验证和内容过滤");
        
        JScrollPane scrollPane = new JScrollPane(contentArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1));
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createRightPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setPreferredSize(new Dimension(350, 0));
        
        // 统计信息面板
        JPanel statsPanel = new JPanel(new BorderLayout());
        statsPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(255, 140, 0), 2),
            "📊 统计信息", TitledBorder.LEFT, TitledBorder.TOP,
            new Font("微软雅黑", Font.BOLD, 11), new Color(255, 140, 0)));
        statsPanel.setBackground(Color.WHITE);
        
        statsArea = new JTextArea();
        statsArea.setEditable(false);
        statsArea.setFont(new Font("Consolas", Font.PLAIN, 10));
        statsArea.setBackground(new Color(255, 255, 240));
        statsArea.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        JScrollPane statsScroll = new JScrollPane(statsArea);
        statsScroll.setPreferredSize(new Dimension(0, 200));
        statsPanel.add(statsScroll, BorderLayout.CENTER);
        
        // 代理流程面板
        JPanel flowPanel = new JPanel(new BorderLayout());
        flowPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(138, 43, 226), 2),
            "🔄 代理工作流程", TitledBorder.LEFT, TitledBorder.TOP,
            new Font("微软雅黑", Font.BOLD, 11), new Color(138, 43, 226)));
        flowPanel.setBackground(Color.WHITE);
        
        proxyFlowArea = new JTextArea();
        proxyFlowArea.setEditable(false);
        proxyFlowArea.setFont(new Font("Consolas", Font.PLAIN, 10));
        proxyFlowArea.setBackground(new Color(250, 245, 255));
        proxyFlowArea.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        JScrollPane flowScroll = new JScrollPane(proxyFlowArea);
        flowPanel.add(flowScroll, BorderLayout.CENTER);
        
        // 使用分割面板
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, statsPanel, flowPanel);
        splitPane.setDividerLocation(200);
        splitPane.setDividerSize(5);
        splitPane.setResizeWeight(0.5);
        
        panel.add(splitPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(100, 100, 100), 1),
            "📋 审计日志", TitledBorder.LEFT, TitledBorder.TOP,
            new Font("微软雅黑", Font.BOLD, 11), new Color(100, 100, 100)));
        panel.setPreferredSize(new Dimension(0, 180));
        panel.setBackground(Color.WHITE);
        
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 10));
        logArea.setBackground(new Color(240, 240, 240));
        logArea.setForeground(new Color(30, 30, 30));
        
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        // 按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));
        buttonPanel.setBackground(Color.WHITE);
        
        JButton clearLogButton = new JButton("清空日志");
        clearLogButton.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        clearLogButton.addActionListener(e -> {
            AuditLogger.clearLogs();
            ProxyMonitor.clear();
            updateLogArea();
            updateStatsArea();
            updateProxyFlowArea();
        });
        buttonPanel.add(clearLogButton);
        
        panel.add(buttonPanel, BorderLayout.EAST);
        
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
            currentUser.resetDailyQuota();
            updateUserInfo();
            updateLogArea();
            updateStatsArea();
            updateProxyFlowArea();
            contentArea.setText("用户已切换，请重新选择内容...");
        }
    }
    
    private void updateUserInfo() {
        if (currentUser != null) {
            String levelText = currentUser.isVip() ? "⭐ VIP用户" : "👤 普通用户";
            String quotaText = currentUser.isVip() ? "无限制" : 
                String.format("%d/%d", currentUser.getUsedQuota(), currentUser.getDailyQuota());
            String color = currentUser.isVip() ? "#0066CC" : "#333333";
            userInfoLabel.setText(String.format("<html><b>当前用户：</b>%s | <b>身份：</b><span style='color:%s'>%s</span> | <b>配额：</b>%s</html>", 
                currentUser.getUsername(), color, levelText, quotaText));
        }
    }
    
    private void displayContent(String contentType, String contentId) {
        if (currentUser == null) {
            contentArea.setText("请先选择用户！");
            return;
        }
        
        long startTime = System.currentTimeMillis();
        IContentService.ContentResult result;
        IContentService realService = "书籍".equals(contentType) ? 
            new BookServiceImpl() : new MusicServiceImpl();
        
        // 根据选择的代理模式创建代理
        if (staticProxyRadio.isSelected()) {
            ContentProxy proxy = new ContentProxy(contentType);
            result = proxy.displayContentWithDelay(currentUser, contentId);
        } else if (dynamicProxyRadio.isSelected()) {
            IContentService proxy = DynamicProxy.createProxy(realService, contentType);
            result = proxy.displayContent(currentUser, contentId);
        } else {
            // 缓存代理：先创建保护代理，再包装缓存代理
            ContentProxy protectionProxy = new ContentProxy(contentType);
            if (cacheProxy == null) {
                cacheProxy = new CacheProxy(protectionProxy);
            }
            result = cacheProxy.displayContent(currentUser, contentId);
        }
        
        long endTime = System.currentTimeMillis();
        
        // 显示结果
        StringBuilder displayText = new StringBuilder();
        displayText.append("═══════════════════════════════════════════════════\n");
        displayText.append("📖 标题：").append(result.getTitle()).append("\n");
        displayText.append("🆔 内容ID：").append(result.getContentId()).append("\n");
        displayText.append("📊 状态：").append(result.isFullContent() ? "✅ 完整内容" : "🔒 试读/试听内容").append("\n");
        displayText.append("⏱️  响应时间：").append(endTime - startTime).append("ms\n");
        displayText.append("💡 提示：").append(result.getMessage()).append("\n");
        displayText.append("═══════════════════════════════════════════════════\n\n");
        displayText.append(result.getContent());
        
        contentArea.setText(displayText.toString());
        contentArea.setCaretPosition(0);
        
        // 更新所有显示区域
        updateUserInfo();
        updateLogArea();
        updateStatsArea();
        updateProxyFlowArea();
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
    
    private void updateStatsArea() {
        ProxyMonitor.MonitorStats stats = ProxyMonitor.getStats();
        CacheProxy.CacheStats cacheStats = cacheProxy != null ? cacheProxy.getCacheStats() : null;
        
        StringBuilder statsText = new StringBuilder();
        statsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        statsText.append("📈 访问统计\n");
        statsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        statsText.append(String.format("总访问次数：%d\n", stats.getTotalAccess()));
        statsText.append(String.format("平均响应时间：%.2f ms\n", stats.getAvgResponseTime()));
        statsText.append(String.format("访问内容数：%d\n", stats.getUniqueContent()));
        statsText.append("\n");
        
        if (cacheStats != null) {
            statsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
            statsText.append("💾 缓存统计\n");
            statsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
            statsText.append(String.format("缓存条目数：%d\n", cacheStats.getCacheSize()));
            statsText.append(String.format("缓存命中：%d 次\n", cacheStats.getHits()));
            statsText.append(String.format("缓存未命中：%d 次\n", cacheStats.getMisses()));
            statsText.append(String.format("缓存命中率：%.1f%%\n", cacheStats.getHitRate()));
        } else {
            statsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
            statsText.append("💾 缓存统计\n");
            statsText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
            statsText.append("当前未使用缓存代理\n");
        }
        
        statsArea.setText(statsText.toString());
    }
    
    private void updateProxyFlowArea() {
        List<ProxyMonitor.ProxyStep> steps = ProxyMonitor.getRecentProxySteps(10);
        StringBuilder flowText = new StringBuilder();
        flowText.append("代理工作流程（最近10步）：\n");
        flowText.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        
        if (steps.isEmpty()) {
            flowText.append("暂无代理流程记录\n");
            flowText.append("请访问内容以查看代理工作流程\n");
        } else {
            for (ProxyMonitor.ProxyStep step : steps) {
                flowText.append(String.format("[%s] %s\n", step.getTimeString(), step.getStep()));
                flowText.append(String.format("    └─ %s\n\n", step.getDescription()));
            }
        }
        
        proxyFlowArea.setText(flowText.toString());
        proxyFlowArea.setCaretPosition(proxyFlowArea.getDocument().getLength());
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            EnhancedMainFrame frame = new EnhancedMainFrame();
            frame.setVisible(true);
        });
    }
}

