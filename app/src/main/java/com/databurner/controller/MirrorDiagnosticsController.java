package com.databurner.controller;

import com.databurner.service.MirrorStatusInfo;
import com.databurner.service.ServerManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * MirrorDiagnosticsController handles session mirror list filtering,
 * summary counting, and mirror status report text formatting for MirrorDiagnosticsActivity.
 */
public class MirrorDiagnosticsController {

    public static class DiagnosticsReport {
        public final String summaryText;
        public final String contentText;

        public DiagnosticsReport(String summaryText, String contentText) {
            this.summaryText = summaryText;
            this.contentText = contentText;
        }
    }

    public static DiagnosticsReport buildReport(ServerManager serverManager, boolean showDynamicExtractedTab) {
        if (serverManager == null) {
            return new DiagnosticsReport("Current Session Mirrors: 0", "Error: ServerManager instance is null.");
        }

        try {
            List<MirrorStatusInfo> allList = serverManager.getSessionMirrorStatusList();
            List<MirrorStatusInfo> filteredList = new ArrayList<>();

            for (MirrorStatusInfo info : allList) {
                boolean isPredefined = "PREDEFINED_CDN".equalsIgnoreCase(info.source);
                if (showDynamicExtractedTab && !isPredefined) {
                    filteredList.add(info);
                } else if (!showDynamicExtractedTab && isPredefined) {
                    filteredList.add(info);
                }
            }

            String category = showDynamicExtractedTab ? "Dynamic Extracted" : "Predefined CDN";
            String summaryStr = String.format(Locale.US, "Current Session %s Mirrors: %d", category, filteredList.size());

            if (filteredList.isEmpty()) {
                String emptyMsg = showDynamicExtractedTab ?
                        "No dynamic extracted mirrors active in this session yet.\n\nTap 'Fresh Web Scrape' to fetch live links from Google SDKs, Ubuntu, and GitHub Releases." :
                        "No predefined CDN mirrors loaded.";
                return new DiagnosticsReport(summaryStr, emptyMsg);
            }

            StringBuilder sb = new StringBuilder();
            int count = 1;
            for (MirrorStatusInfo info : filteredList) {
                String badge;
                if (info.isBlacklisted) {
                    badge = "🚫 [BLACKLISTED / FAILED]";
                } else if (info.activeConnections > 0) {
                    badge = "🔥 [WORKING / STREAMING NOW (" + info.activeConnections + " active thread" + (info.activeConnections > 1 ? "s" : "") + ")]";
                } else if (info.downloadedBytes > 0) {
                    badge = "✅ [IDLE / RECENTLY USED]";
                } else {
                    badge = "⏸️ [IDLE / STANDBY]";
                }

                double mb = info.downloadedBytes / (1024.0 * 1024.0);

                sb.append("────────────────────────────────────────\n");
                sb.append("#").append(count++).append(" ").append(badge).append("\n");
                sb.append("Name       : ").append(info.friendlyName).append("\n");
                sb.append("Test Status: ").append(info.testResultStatus).append("\n");
                sb.append("Active Conn: ").append(info.activeConnections > 0 ? info.activeConnections + " thread(s) downloading" : "0 (Idle)").append("\n");
                sb.append("Data Used  : ").append(String.format(Locale.US, "%.2f MB", mb)).append("\n");
                sb.append("Extracted  : ").append(info.timestamp12Hr).append("\n");
                sb.append("Failures   : ").append(info.failureCount).append("\n");
                sb.append("URL        : ").append(info.url).append("\n\n");
            }

            return new DiagnosticsReport(summaryStr, sb.toString());
        } catch (Exception e) {
            return new DiagnosticsReport("Error loading summary", "Error loading mirror statuses: " + e.getMessage());
        }
    }
}
