package com.mr10.catchit.data.remote

import com.mr10.catchit.domain.model.FileItem
import java.util.Locale

object WebTemplate {
    private const val GITHUB_ICON = "iVBORw0KGgoAAAANSUhEUgAAADAAAAAwCAYAAABXAvmHAAAACXBIWXMAAAsTAAALEwEAmpwYAAABy0lEQVR4nO2Yv0vDQBjFPwYidS9uBf8At06Cg4idXBy7OIn/g7uTo9u5uTo4OIn/g7uTo5uTo5ODi6uTf4CD6F7cCv4B7pW8pEnbtEnS9AbeByVp8u7z3st7970YhmEYhmEYhmEYhmEYhmGY/8N0YI0Hq7E7TidOAXyL58D76Lq8v6i+u7mF3vP/AL61AnzK86R1I+9D9uB7XvP/AHAfWBeP+u6qfB7Z7K8BfH8F+HTmSev0vG/Z7K8BfH8FeNq0Vp6X7MH3vOb/AeA+sPZpY7H67vYOur8C6M5TnieNo+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeYf8AXOaZ+GvI7a9wAAAABJRU5ErkJggg=="
    private const val FB_ICON = "iVBORw0KGgoAAAANSUhEUgAAADAAAAAwCAYAAABXAvmHAAAACXBIWXMAAAsTAAALEwEAmpwYAAABJklEQVR4nO2YwUrDMBRF79In6F7cCv4B7p0EBxE7uTh2cRL/B3cnR7dzc3VwcBL/B3cnRzdHJycHF1cn/wAH0b24FfwD3Ct5SZO2aZOk6Q28D0rS5N3nvZf37nsxDMMwDMMwDMMwDMMwDMMw/IfpwBoPVmN3nE6cAvgWz4H30XV5f1F9d3MLvef/AXxrBfiU50nrRt6H7MH3vOb/AeA+sC4e9d1V+Tyy2V8D+P4K8OnMk9bpeN+y2V8D+P4K8LRprTwv2YPvee3/A8B9YO3TxmL13e0ddH8F0J2nPE8aR9d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsD5h/wBc5pn4a8jtr3AAAAABJRU5ErkJggg=="

    fun getHtml(files: List<FileItem>): String {
        val totalSize = files.sumOf { it.size }
        val fileRows = files.joinToString("") { file ->
            val isMedia = file.mimeType.startsWith("image/") || file.mimeType.startsWith("video/")
            val thumbUrl = if (isMedia) "/thumbnail?path=${file.path}" else ""
            
            """
            <div class="file-card">
                <div class="file-main">
                    ${if (isMedia) "<img src=\"$thumbUrl\" class=\"thumb\" alt=\"\">" else "<div class=\"thumb-placeholder\">${file.name.take(1).uppercase()}</div>"}
                    <div class="file-info">
                        <span class="file-name">${file.name}</span>
                        <span class="file-size">${formatSize(file.size)}</span>
                    </div>
                </div>
                <a href="/download?path=${file.path}" class="download-btn">Download</a>
            </div>
            """.trimIndent()
        }

        return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>CatchIt Web Catch</title>
            <style>
                :root { --primary: #2563FF; --bg: #0A0E1A; --card: #161B2E; --text: #F1F5F9; }
                body { font-family: 'Inter', sans-serif; background: var(--bg); color: var(--text); margin: 0; padding: 20px; display: flex; justify-content: center; }
                .container { width: 100%; max-width: 500px; }
                header { text-align: center; margin-bottom: 30px; }
                .logo { font-size: 3rem; font-weight: 800; color: var(--primary); margin: 0; }
                .subtitle { color: #94A3B8; font-size: 0.9rem; margin-top: 5px; }
                
                .stats-card { background: linear-gradient(135deg, #1E293B, #0F172A); border-radius: 24px; padding: 20px; margin-bottom: 24px; border: 1px solid rgba(255,255,255,0.05); display: flex; justify-content: space-around; }
                .stat-item { text-align: center; }
                .stat-value { display: block; font-weight: 700; font-size: 1.1rem; }
                .stat-label { font-size: 0.75rem; color: #64748B; text-transform: uppercase; }

                .file-list { display: flex; flex-direction: column; gap: 12px; }
                .file-card { background: var(--card); border-radius: 20px; padding: 16px; display: flex; justify-content: space-between; align-items: center; border: 1px solid rgba(255,255,255,0.03); transition: transform 0.2s; }
                .file-card:active { transform: scale(0.98); }
                .file-main { display: flex; align-items: center; overflow: hidden; }
                .thumb { width: 52px; height: 52px; border-radius: 12px; object-fit: cover; margin-right: 14px; background: #232D45; }
                .thumb-placeholder { width: 52px; height: 52px; border-radius: 12px; background: var(--primary); color: white; display: flex; align-items: center; justify-content: center; font-weight: 800; margin-right: 14px; }
                .file-info { display: flex; flex-direction: column; overflow: hidden; }
                .file-name { font-weight: 600; font-size: 0.95rem; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
                .file-size { font-size: 0.8rem; color: #64748B; margin-top: 2px; }
                
                .download-btn { background: var(--primary); color: white; text-decoration: none; padding: 10px 18px; border-radius: 12px; font-weight: 700; font-size: 0.85rem; }
                
                .download-all { display: block; width: 100%; background: #F1F5F9; color: #0F172A; text-align: center; text-decoration: none; padding: 16px; border-radius: 20px; font-weight: 800; margin-top: 30px; box-shadow: 0 10px 30px rgba(37,99,255,0.2); }
                
                .footer { text-align: center; margin-top: 50px; padding-top: 20px; border-top: 1px solid #232D45; color: #64748B; font-size: 0.8rem; }
                .dev-info { margin-top: 10px; font-weight: 600; color: var(--primary); }
                .social { display: flex; justify-content: center; gap: 20px; margin-top: 15px; }
                .social img { width: 28px; height: 28px; filter: grayscale(1) invert(0.5); opacity: 0.6; }
            </style>
        </head>
        <body>
            <div class="container">
                <header>
                    <div class="logo">CatchIt</div>
                    <div class="subtitle">High-speed Wireless Transfer</div>
                </header>

                <div class="stats-card">
                    <div class="stat-item">
                        <span class="stat-value">${files.size}</span>
                        <span class="stat-label">Files</span>
                    </div>
                    <div class="stat-item">
                        <span class="stat-value">${formatSize(totalSize)}</span>
                        <span class="stat-label">Total Size</span>
                    </div>
                </div>

                <div class="file-list">
                    $fileRows
                </div>

                <a href="#" class="download-all" onclick="alert('Download All coming soon in v3.0!')">Download All Package</a>

                <div class="footer">
                    <div>Powered by CatchIt P2P Engine</div>
                    <div class="dev-info">Developed by Rakibul Hasan</div>
                    <div class="social">
                        <a href="https://github.com/mr-10"><img src="data:image/png;base64,$GITHUB_ICON"></a>
                        <a href="https://facebook.com/youcancallmeRakib"><img src="data:image/png;base64,$FB_ICON"></a>
                    </div>
                </div>
            </div>
        </body>
        </html>
        """.trimIndent()
    }

    private fun formatSize(size: Long): String {
        if (size <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
        return String.format(Locale.US, "%.1f %s", size / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
    }
}
