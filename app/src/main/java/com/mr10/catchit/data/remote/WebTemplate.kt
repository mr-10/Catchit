package com.mr10.catchit.data.remote

import com.mr10.catchit.domain.model.FileItem
import java.util.Locale

object WebTemplate {
    // Base64 encoded icons for offline support
    private const val GITHUB_ICON = "iVBORw0KGgoAAAANSUhEUgAAADAAAAAwCAYAAABXAvmHAAAACXBIWXMAAAsTAAALEwEAmpwYAAABy0lEQVR4nO2Yv0vDQBjFPwYidS9uBf8At06Cg4idXBy7OIn/g7uTo9u5uTo4OIn/g7uTo5uTo5ODi6uTf4CD6F7cCv4B7pW8pEnbtEnS9AbeByVp8u7z3st7970YhmEYhmEYhmEYhmEYhmGY/8N0YI0Hq7E7TidOAXyL58D76Lq8v6i+u7mF3vP/AL61AnzK86R1I+9D9uB7XvP/AHAfWBeP+u6qfB7Z7K8BfH8F+HTmSev0vG/Z7K8BfH8FeNq0Vp6X7MH3vOb/AeA+sPZpY7H67vYOur8C6M5TnieNo+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeAnAL7L66Q18ryp7+u873nS9GZ/DeYf8AXOaZ+GvI7a9wAAAABJRU5ErkJggg=="
    private const val FB_ICON = "iVBORw0KGgoAAAANSUhEUgAAADAAAAAwCAYAAABXAvmHAAAACXBIWXMAAAsTAAALEwEAmpwYAAABJklEQVR4nO2YwUrDMBRF79In6F7cCv4B7p0EBxE7uTh2cRL/B3cnR7dzc3VwcBL/B3cnRzdHJycHF1cn/wAH0b24FfwD3Ct5SZO2aZOk6Q28D0rS5N3nvZf37nsxDMMwDMMwDMMwDMMwDMMw/IfpwBoPVmN3nE6cAvgWz4H30XV5f1F9d3MLvef/AXxrBfiU50nrRt6H7MH3vOb/AeA+sC4e9d1V+Tyy2V8D+P4K8OnMk9bpeN+y2V8D+P4K8LRprTwv2YPvee3/A8B9YO3TxmL13e0ddH8F0J2nPE8aR9d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsBPALyX10lr5HlT39d53/Ok6c3+GsD5h/wBc5pn4a8jtr3AAAAABJRU5ErkJggg=="

    fun getHtml(files: List<FileItem>): String {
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
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>CatchIt Web Portal</title>
            <style>
                body { 
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; 
                    background: #0A0E1A; 
                    color: white; 
                    margin: 0; 
                    padding: 20px; 
                    display: flex;
                    justify-content: center;
                }
                .container { width: 100%; max-width: 500px; }
                header { text-align: center; margin-bottom: 30px; margin-top: 20px; }
                h1 { color: #00D4FF; margin: 0; font-size: 2.2em; letter-spacing: -1px; }
                p { color: #888; margin-top: 8px; font-size: 0.95em; }
                .file-card { 
                    background: #161B2E; 
                    border-radius: 16px; 
                    padding: 15px; 
                    margin-bottom: 16px; 
                    display: flex; 
                    justify-content: space-between; 
                    align-items: center; 
                    border: 1px solid #232D45;
                    box-shadow: 0 4px 20px rgba(0,0,0,0.2);
                }
                .file-main { display: flex; align-items: center; overflow: hidden; margin-right: 15px; }
                .thumb { width: 48px; height: 48px; border-radius: 8px; object-fit: cover; margin-right: 12px; background: #232D45; }
                .thumb-placeholder { width: 48px; height: 48px; border-radius: 8px; background: #00D4FF; color: #0A0E1A; display: flex; align-items: center; justify-content: center; font-weight: bold; margin-right: 12px; flex-shrink: 0; }
                .file-info { display: flex; flex-direction: column; overflow: hidden; }
                .file-name { font-weight: 600; margin-bottom: 4px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; font-size: 1.0em; }
                .file-size { font-size: 0.8em; color: #6B7AA1; }
                .download-btn { 
                    background: linear-gradient(135deg, #00B0FF, #0081CB); 
                    color: white; 
                    text-decoration: none; 
                    padding: 8px 16px; 
                    border-radius: 10px; 
                    font-weight: bold; 
                    font-size: 0.85em;
                    flex-shrink: 0;
                }
                .catchit-promo { background: linear-gradient(135deg, #1e2641, #0a0e1a); border: 2px solid #00D4FF; border-radius: 20px; padding: 25px; text-align: center; margin: 40px 0; position: relative; overflow: hidden; }
                .catchit-promo::before { content: ''; position: absolute; top: -50%; left: -50%; width: 200%; height: 200%; background: radial-gradient(circle, rgba(0,212,255,0.1) 0%, transparent 70%); pointer-events: none; }
                .promo-logo { width: 64px; height: 64px; margin-bottom: 15px; border-radius: 12px; }
                .promo-title { font-size: 1.3em; font-weight: 800; color: #00D4FF; margin-bottom: 5px; }
                .promo-text { font-size: 0.9em; color: #ccc; margin-bottom: 20px; }
                .dev-info { text-align: center; margin-top: 20px; padding: 20px; border-top: 1px solid #232D45; }
                .dev-info h3 { margin: 0; color: #00D4FF; font-size: 1.1em; }
                .dev-info p { font-size: 0.85em; color: #888; line-height: 1.5; margin-bottom: 15px; }
                .social-icons { display: flex; justify-content: center; gap: 25px; }
                .social-icons a { display: block; width: 32px; height: 32px; transition: transform 0.2s; }
                .social-icons a:active { transform: scale(0.9); }
                .social-icons img { width: 100%; height: 100%; border-radius: 6px; }
            </style>
        </head>
        <body>
            <div class="container">
                <header>
                    <h1>CatchIt</h1>
                    <p>High-speed wireless file transfer</p>
                </header>
                <div id="file-list">
                    $fileRows
                </div>
                
                <div class="catchit-promo">
                    <img src="/logo" class="promo-logo" alt="CatchIt">
                    <div class="promo-title">Install CatchIt App</div>
                    <div class="promo-text">Get ultra-fast transfers and smart file management on your device.</div>
                    <a href="/download/catchit" class="download-btn" style="padding: 12px 30px; font-size: 1em; border-radius: 15px;">Download APK</a>
                </div>

                <div class="dev-info">
                    <h3>Rakibul Hasan</h3>
                    <p>Economics Student · AI Executor · Bangladesh</p>
                    <div class="social-icons">
                        <a href="https://github.com/mr-10" target="_blank">
                            <img src="data:image/png;base64,$GITHUB_ICON" alt="GitHub">
                        </a>
                        <a href="https://www.facebook.com/youcancallmeRakib/" target="_blank">
                            <img src="data:image/png;base64,$FB_ICON" alt="Facebook">
                        </a>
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
