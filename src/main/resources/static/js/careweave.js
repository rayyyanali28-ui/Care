/* ============================================================================
   CareWeave Client-Side Coordination & Real-Time WebSocket Script
   ============================================================================ */

document.addEventListener('DOMContentLoaded', function () {
    if (window.lucide && typeof window.lucide.createIcons === 'function') {
        window.lucide.createIcons();
    }

    initSidebarControls();
    initCopyButtons();
    initWebSocketUpdates();
});

function initSidebarControls() {
    const collapseBtn = document.getElementById('sidebarCollapseBtn');
    const mobileMenuBtn = document.getElementById('mobileMenuBtn');
    const sidebar = document.getElementById('cwSidebar');
    const backdrop = document.getElementById('cwSidebarBackdrop');

    if (collapseBtn && sidebar) {
        collapseBtn.addEventListener('click', function () {
            sidebar.classList.toggle('collapsed');
            document.body.classList.toggle('sidebar-collapsed');
        });
    }

    if (mobileMenuBtn && sidebar && backdrop) {
        mobileMenuBtn.addEventListener('click', function () {
            sidebar.classList.add('mobile-open');
            backdrop.classList.add('show');
        });
        backdrop.addEventListener('click', function () {
            sidebar.classList.remove('mobile-open');
            backdrop.classList.remove('show');
        });
    }
}

function initCopyButtons() {
    document.querySelectorAll('[data-copy-text]').forEach(function (btn) {
        btn.addEventListener('click', function () {
            const text = btn.getAttribute('data-copy-text');
            if (!text) return;
            navigator.clipboard.writeText(text).then(function () {
                const orig = btn.innerHTML;
                btn.innerHTML = 'Copied!';
                setTimeout(function () {
                    btn.innerHTML = orig;
                    if (window.lucide) window.lucide.createIcons();
                }, 1800);
            });
        });
    });
}

function initWebSocketUpdates() {
    const familyMeta = document.querySelector('meta[name="cw-family-id"]');
    if (!familyMeta) return;

    const familyId = familyMeta.getAttribute('content');
    if (!familyId || typeof SockJS === 'undefined' || typeof Stomp === 'undefined') {
        return;
    }

    try {
        const socket = new SockJS('/ws');
        const stompClient = Stomp.over(socket);
        stompClient.debug = null;

        stompClient.connect({}, function () {
            stompClient.subscribe('/topic/family/' + familyId + '/events', function (message) {
                try {
                    const payload = JSON.parse(message.body);
                    handleRealtimeEvent(payload);
                } catch (e) {
                    console.debug('Failed to parse realtime event', e);
                }
            });

            stompClient.subscribe('/user/queue/notifications', function (message) {
                try {
                    const payload = JSON.parse(message.body);
                    showCareWeaveToast(payload.title, payload.message, payload.severity);
                    refreshNotificationBadge();
                } catch (e) {
                    console.debug('Failed to parse user notification', e);
                }
            });
        });
    } catch (err) {
        console.debug('WebSocket connection unavailable', err);
    }
}

function handleRealtimeEvent(payload) {
    if (payload.title) {
        showCareWeaveToast(payload.title, payload.message || '', payload.severity || 'INFO');
    }
    refreshNotificationBadge();

    // If user is on a live dashboard, refresh cleanly after brief delay so tasks/status stay current
    const autoRefreshEl = document.querySelector('[data-cw-live-refresh="true"]');
    if (autoRefreshEl && (payload.eventType === 'TASK_UPDATED' || payload.eventType === 'REQUEST_UPDATED' || payload.eventType === 'AVAILABILITY_UPDATED')) {
        setTimeout(function () {
            window.location.reload();
        }, 1400);
    }
}

function refreshNotificationBadge() {
    fetch('/api/notifications')
        .then(function (resp) { return resp.ok ? resp.json() : null; })
        .then(function (data) {
            if (!data) return;
            document.querySelectorAll('.cw-notif-badge').forEach(function (badge) {
                if (data.unreadCount > 0) {
                    badge.textContent = data.unreadCount;
                    badge.classList.remove('d-none');
                } else {
                    badge.classList.add('d-none');
                }
            });
        })
        .catch(function () {});
}

function showCareWeaveToast(title, message, severity) {
    let container = document.getElementById('cwToastContainer');
    if (!container) {
        container = document.createElement('div');
        container.id = 'cwToastContainer';
        container.className = 'cw-toast-container';
        document.body.appendChild(container);
    }

    const toast = document.createElement('div');
    toast.className = 'cw-toast' + (severity === 'CRITICAL' ? ' critical' : '');
    toast.innerHTML =
        '<div class="d-flex justify-content-between align-items-start gap-2">' +
            '<div>' +
                '<div class="fw-semibold small">' + escapeHtml(title) + '</div>' +
                (message ? '<div class="text-muted small mt-1">' + escapeHtml(message) + '</div>' : '') +
            '</div>' +
            '<button type="button" class="btn-close btn-sm" aria-label="Close"></button>' +
        '</div>';

    toast.querySelector('.btn-close').addEventListener('click', function () {
        toast.remove();
    });

    container.appendChild(toast);
    setTimeout(function () {
        if (toast.parentNode) toast.remove();
    }, 6500);
}

function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}
