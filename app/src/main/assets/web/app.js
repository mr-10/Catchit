// CatchIt Web Application Logic

let rawSharedFiles = [];
let selectedFileIds = new Set();
let currentCategory = 'ALL';
let currentSort = 'NEWEST_FIRST';
let stagedFilesForUpload = [];

// DOM Elements
const connectedDeviceName = document.getElementById('connectedDeviceName');
const categoryTabs = document.getElementById('categoryTabs');
const selectAllCheckbox = document.getElementById('selectAllCheckbox');
const selectionCountText = document.getElementById('selectionCountText');
const sortSelect = document.getElementById('sortSelect');
const fileList = document.getElementById('fileList');
const downloadSelectedBtn = document.getElementById('downloadSelectedBtn');
const downloadSelectedText = document.getElementById('downloadSelectedText');

const dropZone = document.getElementById('dropZone');
const fileInput = document.getElementById('fileInput');
const browseFilesBtn = document.getElementById('browseFilesBtn');
const stagingContainer = document.getElementById('stagingContainer');
const stagingList = document.getElementById('stagingList');
const selectedFilesCount = document.getElementById('selectedFilesCount');
const clearStagingBtn = document.getElementById('clearStagingBtn');
const sendToPhoneBtn = document.getElementById('sendToPhoneBtn');
const transfersList = document.getElementById('transfersList');

// Initial Setup
document.addEventListener('DOMContentLoaded', () => {
    initEventListeners();
    fetchSession();
    fetchSharedFiles();
    fetchTransfers();

    // Auto refresh manifest & transfer status every 3 seconds
    setInterval(() => {
        fetchSharedFiles(true);
        fetchTransfers();
    }, 3000);
});

function initEventListeners() {
    // Category Tabs
    categoryTabs.addEventListener('click', (e) => {
        if (e.target.classList.contains('tab-btn')) {
            document.querySelectorAll('.tab-btn').forEach(btn => btn.classList.remove('active'));
            e.target.classList.add('active');
            currentCategory = e.target.getAttribute('data-category');
            renderFileList();
        }
    });

    // Select All
    selectAllCheckbox.addEventListener('change', (e) => {
        const displayedFiles = getFilteredAndSortedFiles();
        if (e.target.checked) {
            displayedFiles.forEach(f => selectedFileIds.add(f.id));
        } else {
            selectedFileIds.clear();
        }
        renderFileList();
        updateSelectionUI();
    });

    // Sort Dropdown
    sortSelect.addEventListener('change', (e) => {
        currentSort = e.target.value;
        renderFileList();
    });

    // Download Selected
    downloadSelectedBtn.addEventListener('click', () => {
        if (selectedFileIds.size === 0) return;
        const idsArray = Array.from(selectedFileIds);
        if (idsArray.length === 1) {
            window.location.href = `/api/download/${idsArray[0]}`;
        } else {
            window.location.href = `/api/download-batch?ids=${idsArray.join(',')}`;
        }
    });

    // Drag & Drop & Browse
    browseFilesBtn.addEventListener('click', () => fileInput.click());
    dropZone.addEventListener('click', (e) => {
        if (e.target === dropZone || e.target.closest('.drop-icon-box') || e.target.closest('.drop-title') || e.target.closest('.drop-subtitle')) {
            fileInput.click();
        }
    });

    fileInput.addEventListener('change', (e) => {
        if (e.target.files.length > 0) {
            addFilesToStaging(Array.from(e.target.files));
            fileInput.value = '';
        }
    });

    dropZone.addEventListener('dragover', (e) => {
        e.preventDefault();
        dropZone.classList.add('drag-over');
    });

    dropZone.addEventListener('dragleave', () => dropZone.classList.remove('drag-over'));

    dropZone.addEventListener('drop', (e) => {
        e.preventDefault();
        dropZone.classList.remove('drag-over');
        if (e.dataTransfer.files.length > 0) {
            addFilesToStaging(Array.from(e.dataTransfer.files));
        }
    });

    clearStagingBtn.addEventListener('click', () => {
        stagedFilesForUpload = [];
        renderStagingList();
    });

    sendToPhoneBtn.addEventListener('click', () => {
        if (stagedFilesForUpload.length > 0) {
            sendFilesToPhone();
        }
    });
}

// Fetch Session Information
async function fetchSession() {
    try {
        const res = await fetch('/api/session');
        if (res.ok) {
            const data = await res.json();
            if (data.deviceName) {
                connectedDeviceName.innerText = `Connected to ${data.deviceName}`;
            }
        }
    } catch (e) {
        console.warn('Session endpoint failed, using default info', e);
    }
}

// Fetch Shared Files Manifest from Android
async function fetchSharedFiles(isSilent = false) {
    if (!isSilent && rawSharedFiles.length === 0) {
        fileList.innerHTML = `
            <div class="loading-state">
                <div class="spinner"></div>
                <p>Loading files from phone...</p>
            </div>
        `;
    }

    try {
        const res = await fetch('/api/files');
        if (!res.ok) throw new Error('Failed to fetch files');
        const files = await res.json();

        // Compare if files changed to avoid flickering
        const isChanged = JSON.stringify(files) !== JSON.stringify(rawSharedFiles);
        if (isChanged) {
            rawSharedFiles = files;
            // Clean selected set of removed files
            const existingIds = new Set(files.map(f => f.id));
            selectedFileIds = new Set(Array.from(selectedFileIds).filter(id => existingIds.has(id)));
            renderFileList();
            updateSelectionUI();
        }
    } catch (e) {
        if (!isSilent) {
            fileList.innerHTML = `
                <div class="empty-state">
                    <span class="material-icons-rounded" style="font-size: 36px; color: #EF4444; margin-bottom: 8px;">error_outline</span>
                    <p>Unable to connect to CatchIt on Android.</p>
                </div>
            `;
        }
    }
}

// Filter and Sort Helper
function getFilteredAndSortedFiles() {
    let filtered = rawSharedFiles;
    if (currentCategory !== 'ALL') {
        filtered = filtered.filter(f => f.category === currentCategory);
    }

    return filtered.sort((a, b) => {
        switch (currentSort) {
            case 'LARGE_FIRST': return b.size - a.size;
            case 'SMALL_FIRST': return a.size - b.size;
            case 'NEWEST_FIRST': return (b.dateModified || 0) - (a.dateModified || 0);
            case 'OLDEST_FIRST': return (a.dateModified || 0) - (b.dateModified || 0);
            case 'NAME_AZ': return a.name.localeCompare(b.name);
            default: return 0;
        }
    });
}

// Render Shared Files List
function renderFileList() {
    const files = getFilteredAndSortedFiles();

    if (files.length === 0) {
        fileList.innerHTML = `
            <div class="empty-state">
                <span class="material-icons-rounded" style="font-size: 40px; color: #9CA3AF; margin-bottom: 8px;">inventory_2</span>
                <p>No files selected on phone yet.<br>Select files in CatchIt app to share!</p>
            </div>
        `;
        return;
    }

    fileList.innerHTML = files.map(file => {
        const isChecked = selectedFileIds.has(file.id);
        const iconName = getIconForCategory(file.category);
        const ext = getFileExtension(file.name);
        const hasThumb = file.category === 'IMAGES' || file.category === 'VIDEOS';
        const thumbUrl = `/thumb/${file.id}`;

        return `
            <div class="file-item ${isChecked ? 'selected' : ''}" data-id="${file.id}">
                <input type="checkbox" class="custom-checkbox file-checkbox" ${isChecked ? 'checked' : ''} onchange="toggleFileSelection(${file.id})">

                <div class="file-thumb-container">
                    ${hasThumb
                        ? `<img src="${thumbUrl}" class="file-thumb-img" onerror="this.style.display='none'; this.nextElementSibling.style.display='block';">
                           <span class="material-icons-rounded file-thumb-icon" style="display:none">${iconName}</span>`
                        : `<span class="material-icons-rounded file-thumb-icon">${iconName}</span>`
                    }
                </div>

                <div class="file-details">
                    <div class="file-name" title="${escapeHtml(file.name)}">${escapeHtml(file.name)}</div>
                    <div class="file-meta">${formatBytes(file.size)} • ${ext.toUpperCase()}</div>
                </div>

                <a href="/api/download/${file.id}" class="btn-download-item">
                    <span class="material-icons-rounded" style="font-size:16px;">download</span>
                    Download
                </a>
            </div>
        `;
    }).join('');

    updateSelectionUI();
}

function toggleFileSelection(id) {
    if (selectedFileIds.has(id)) {
        selectedFileIds.delete(id);
    } else {
        selectedFileIds.add(id);
    }
    renderFileList();
    updateSelectionUI();
}

function updateSelectionUI() {
    const count = selectedFileIds.size;
    let totalBytes = 0;
    rawSharedFiles.forEach(f => {
        if (selectedFileIds.has(f.id)) totalBytes += f.size;
    });

    selectionCountText.innerText = `${count} file${count === 1 ? '' : 's'} selected • ${formatBytes(totalBytes)}`;

    if (count > 0) {
        downloadSelectedBtn.removeAttribute('disabled');
        downloadSelectedText.innerText = `Download Selected (${count}) - ${formatBytes(totalBytes)}`;
    } else {
        downloadSelectedBtn.setAttribute('disabled', 'true');
        downloadSelectedText.innerText = `Download Selected (0)`;
    }

    const currentDisplayed = getFilteredAndSortedFiles();
    if (currentDisplayed.length > 0 && currentDisplayed.every(f => selectedFileIds.has(f.id))) {
        selectAllCheckbox.checked = true;
    } else {
        selectAllCheckbox.checked = false;
    }
}

// Staging (Upload) Helpers
function addFilesToStaging(files) {
    files.forEach(f => {
        if (!stagedFilesForUpload.some(existing => existing.name === f.name && existing.size === f.size)) {
            stagedFilesForUpload.push(f);
        }
    });
    renderStagingList();
}

function removeStagedFile(index) {
    stagedFilesForUpload.splice(index, 1);
    renderStagingList();
}

function renderStagingList() {
    if (stagedFilesForUpload.length === 0) {
        stagingContainer.style.display = 'none';
        sendToPhoneBtn.setAttribute('disabled', 'true');
        return;
    }

    stagingContainer.style.display = 'block';
    sendToPhoneBtn.removeAttribute('disabled');
    selectedFilesCount.innerText = `Selected Files (${stagedFilesForUpload.length})`;

    stagingList.innerHTML = stagedFilesForUpload.map((file, idx) => `
        <div class="staging-item">
            <div class="staging-file-info">
                <span class="material-icons-rounded icon-orange" style="font-size:18px;">insert_drive_file</span>
                <span class="staging-file-name" title="${escapeHtml(file.name)}">${escapeHtml(file.name)}</span>
                <span class="staging-file-size">(${formatBytes(file.size)})</span>
            </div>
            <button class="btn-remove-staging" onclick="removeStagedFile(${idx})">
                <span class="material-icons-rounded" style="font-size:18px;">close</span>
            </button>
        </div>
    `).join('');
}

// Send Files to Phone (Upload Execution)
async function sendFilesToPhone() {
    if (stagedFilesForUpload.length === 0) return;

    const filesToUpload = [...stagedFilesForUpload];
    stagedFilesForUpload = [];
    renderStagingList();

    for (let i = 0; i < filesToUpload.length; i++) {
        const file = filesToUpload[i];
        await uploadSingleFile(file, i + 1, filesToUpload.length);
    }

    fetchTransfers();
}

function uploadSingleFile(file, index, total) {
    return new Promise((resolve) => {
        const formData = new FormData();
        formData.append('file', file, file.name);

        const xhr = new XMLHttpRequest();
        const uploadUrl = `/api/upload?file=${encodeURIComponent(file.name)}`;
        xhr.open('POST', uploadUrl, true);

        // Track live transfer progress
        xhr.upload.onprogress = (e) => {
            if (e.lengthComputable) {
                const percent = Math.round((e.loaded / e.total) * 100);
                updateTransferProgressUI(file.name, percent, e.loaded, e.total);
            }
        };

        xhr.onload = () => {
            if (xhr.status === 200 || xhr.status === 201) {
                updateTransferCompletedUI(file.name, file.size);
            } else {
                updateTransferFailedUI(file.name, xhr.responseText || 'Upload failed');
            }
            resolve();
        };

        xhr.onerror = () => {
            updateTransferFailedUI(file.name, 'Network Connection Error');
            resolve();
        };

        xhr.send(formData);
    });
}

// Fetch Active and Completed Transfers Status
async function fetchTransfers() {
    try {
        const res = await fetch('/api/transfers');
        if (res.ok) {
            const transfers = await res.json();
            renderTransfersList(transfers);
        }
    } catch (e) {
        console.warn('Transfers status polling skipped', e);
    }
}

function renderTransfersList(transfers) {
    if (!transfers || transfers.length === 0) {
        transfersList.innerHTML = `
            <div class="empty-transfers">
                <span class="material-icons-rounded" style="font-size:32px;">swap_horiz</span>
                <p>No recent file transfers yet.</p>
            </div>
        `;
        return;
    }

    transfersList.innerHTML = transfers.map(t => {
        const isFinished = t.status === 'COMPLETED';
        const isFailed = t.status === 'FAILED';
        const statusClass = isFinished ? 'completed' : (isFailed ? 'failed' : 'transferring');
        const icon = isFinished ? 'check_circle' : (isFailed ? 'error' : 'upload');

        return `
            <div class="transfer-item">
                <div class="transfer-status-icon ${statusClass}">
                    <span class="material-icons-rounded" style="font-size: 20px;">${icon}</span>
                </div>
                <div class="transfer-details">
                    <div class="transfer-file-name" title="${escapeHtml(t.fileName)}">${escapeHtml(t.fileName)}</div>
                    <div class="transfer-subtext">${t.status} • ${formatBytes(t.fileSize)}</div>
                    ${!isFinished && !isFailed ? `
                        <div class="progress-bar-wrap">
                            <div class="progress-bar-fill" style="width: ${t.progress || 0}%"></div>
                        </div>
                    ` : ''}
                </div>
                <div class="transfer-time">${formatTimeAgo(t.timestamp)}</div>
            </div>
        `;
    }).join('');
}

function updateTransferProgressUI(fileName, percent, loaded, total) {
    let existingItem = document.getElementById(`transfer-${fileName.replace(/\W/g, '_')}`);
    if (!existingItem) {
        const html = `
            <div class="transfer-item" id="transfer-${fileName.replace(/\W/g, '_')}">
                <div class="transfer-status-icon transferring">
                    <span class="material-icons-rounded" style="font-size: 20px;">upload</span>
                </div>
                <div class="transfer-details">
                    <div class="transfer-file-name">${escapeHtml(fileName)}</div>
                    <div class="transfer-subtext" id="subtext-${fileName.replace(/\W/g, '_')}">Uploading • ${percent}%</div>
                    <div class="progress-bar-wrap">
                        <div class="progress-bar-fill" id="bar-${fileName.replace(/\W/g, '_')}" style="width: ${percent}%"></div>
                    </div>
                </div>
                <div class="transfer-time">Just now</div>
            </div>
        `;
        transfersList.insertAdjacentHTML('afterbegin', html);
    } else {
        const subtext = document.getElementById(`subtext-${fileName.replace(/\W/g, '_')}`);
        const bar = document.getElementById(`bar-${fileName.replace(/\W/g, '_')}`);
        if (subtext) subtext.innerText = `Uploading • ${percent}% (${formatBytes(loaded)} / ${formatBytes(total)})`;
        if (bar) bar.style.width = `${percent}%`;
    }
}

function updateTransferCompletedUI(fileName, fileSize) {
    const el = document.getElementById(`transfer-${fileName.replace(/\W/g, '_')}`);
    if (el) {
        el.outerHTML = `
            <div class="transfer-item">
                <div class="transfer-status-icon completed">
                    <span class="material-icons-rounded" style="font-size: 20px;">check_circle</span>
                </div>
                <div class="transfer-details">
                    <div class="transfer-file-name">${escapeHtml(fileName)}</div>
                    <div class="transfer-subtext">Sent to Phone • ${formatBytes(fileSize)}</div>
                </div>
                <div class="transfer-time">Just now</div>
            </div>
        `;
    }
}

function updateTransferFailedUI(fileName, reason) {
    const el = document.getElementById(`transfer-${fileName.replace(/\W/g, '_')}`);
    if (el) {
        el.outerHTML = `
            <div class="transfer-item">
                <div class="transfer-status-icon failed">
                    <span class="material-icons-rounded" style="font-size: 20px;">error</span>
                </div>
                <div class="transfer-details">
                    <div class="transfer-file-name">${escapeHtml(fileName)}</div>
                    <div class="transfer-subtext" style="color:#EF4444;">Failed: ${escapeHtml(reason)}</div>
                </div>
                <div class="transfer-time">Just now</div>
            </div>
        `;
    }
}

// Utility Functions
function getIconForCategory(cat) {
    switch (cat) {
        case 'IMAGES': return 'image';
        case 'VIDEOS': return 'movie';
        case 'MUSIC': return 'music_note';
        case 'DOCUMENTS': return 'description';
        case 'APPS': return 'android';
        default: return 'insert_drive_file';
    }
}

function getFileExtension(filename) {
    if (!filename) return 'FILE';
    const parts = filename.split('.');
    return parts.length > 1 ? parts.pop() : 'FILE';
}

function formatBytes(bytes, decimals = 1) {
    if (bytes <= 0) return '0 B';
    const k = 1024;
    const dm = decimals < 0 ? 0 : decimals;
    const sizes = ['B', 'KB', 'MB', 'GB', 'TB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(dm)) + ' ' + sizes[i];
}

function escapeHtml(text) {
    if (!text) return '';
    return text.replace(/&/g, "&amp;")
               .replace(/</g, "&lt;")
               .replace(/>/g, "&gt;")
               .replace(/"/g, "&quot;")
               .replace(/'/g, "&#039;");
}

function formatTimeAgo(timestamp) {
    if (!timestamp) return 'Just now';
    const seconds = Math.floor((Date.now() - timestamp) / 1000);
    if (seconds < 60) return 'Just now';
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) return `${minutes} min ago`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours} hr ago`;
    return `${Math.floor(hours / 24)} d ago`;
}
