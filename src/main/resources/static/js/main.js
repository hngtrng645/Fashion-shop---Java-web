/**
 * FASHION SHOP - MAIN JAVASCRIPT
 */

// Định dạng tiền tệ VND
function formatCurrencyVND(amount) {
    return new Intl.NumberFormat('vi-VN', {
        style: 'currency',
        currency: 'VND'
    }).format(amount);
}

// Bật/tắt ẩn hiện mật khẩu
function togglePasswordVisibility(inputId, iconId) {
    const pwdInput = document.getElementById(inputId);
    const eyeIcon = document.getElementById(iconId);
    if (!pwdInput || !eyeIcon) return;

    if (pwdInput.type === 'password') {
        pwdInput.type = 'text';
        eyeIcon.classList.remove('bi-eye');
        eyeIcon.classList.add('bi-eye-slash');
    } else {
        pwdInput.type = 'password';
        eyeIcon.classList.remove('bi-eye-slash');
        eyeIcon.classList.add('bi-eye');
    }
}

// Bootstrap form validation
document.addEventListener('DOMContentLoaded', function () {
    const forms = document.querySelectorAll('.needs-validation');
    Array.from(forms).forEach(function (form) {
        form.addEventListener('submit', function (event) {
            if (!form.checkValidity()) {
                event.preventDefault();
                event.stopPropagation();
            }
            form.classList.add('was-validated');
        }, false);
    });
});
/* ===== Floating AI Stylist Pop-up Logic ===== */
let initialAiWelcomeHtml = null;

function toggleAiWidget(forceState) {
    const popup = document.getElementById('aiChatPopup');
    const toggleBtn = document.getElementById('aiWidgetToggleBtn');
    if (!popup) return;

    const nextOpen = typeof forceState === 'boolean'
        ? forceState
        : !popup.classList.contains('is-open');

    popup.classList.toggle('is-open', nextOpen);
    if (toggleBtn) {
        toggleBtn.setAttribute('aria-expanded', String(nextOpen));
    }
    if (nextOpen) {
        setTimeout(() => document.getElementById('aiWidgetInput')?.focus(), 120);
    }
}

function resetAiWidget() {
    const box = document.getElementById('aiWidgetMessages');
    if (!box) return;
    if (!initialAiWelcomeHtml) {
        initialAiWelcomeHtml = box.innerHTML;
    } else {
        box.innerHTML = initialAiWelcomeHtml;
    }
}

function appendAiMessage(role, content, isHtml = false) {
    const box = document.getElementById('aiWidgetMessages');
    if (!box) return null;

    const div = document.createElement('div');
    div.className = `ai-msg ${role === 'user' ? 'ai-msg-user' : 'ai-msg-bot'}`;
    if (isHtml) {
        div.innerHTML = content;
    } else {
        div.textContent = content;
    }
    box.appendChild(div);
    box.scrollTop = box.scrollHeight;
    return div;
}

function sendQuickPrompt(text) {
    toggleAiWidget(true);
    const input = document.getElementById('aiWidgetInput');
    if (input) {
        input.value = text;
    }
    sendAiQuestion(text);
}

function submitAiWidget(event) {
    event.preventDefault();
    const input = document.getElementById('aiWidgetInput');
    if (!input) return;
    const message = input.value.trim();
    if (!message) return;
    input.value = '';
    sendAiQuestion(message);
}

async function sendAiQuestion(message) {
    const sendBtn = document.getElementById('aiWidgetSendBtn');
    appendAiMessage('user', message, false);
    const typingEl = appendAiMessage('bot', '<span class="text-muted">Đang tìm gợi ý phù hợp...</span>', true);

    if (sendBtn) sendBtn.disabled = true;
    try {
        const body = new URLSearchParams({ message });
        const res = await fetch('/ai/ask', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
            body: body.toString()
        });
        const data = await res.json();
        const answer = data.answer || data.reply || data.message || 'Mình chưa nhận được phản hồi, bạn thử lại nhé.';
        if (typingEl) {
            typingEl.innerHTML = answer;
        }
    } catch (err) {
        if (typingEl) {
            typingEl.innerHTML = '<span class="text-danger">Không kết nối được tới trợ lý AI. Vui lòng thử lại.</span>';
        }
    } finally {
        if (sendBtn) sendBtn.disabled = false;
        const box = document.getElementById('aiWidgetMessages');
        if (box) box.scrollTop = box.scrollHeight;
    }
}

document.addEventListener('DOMContentLoaded', () => {
    const box = document.getElementById('aiWidgetMessages');
    if (box && !initialAiWelcomeHtml) {
        initialAiWelcomeHtml = box.innerHTML;
    }

    // Khi bấm nút "Trợ lý AI Stylist" trên navbar, mở cửa sổ nhỏ tại chỗ thay vì chuyển trang
    document.querySelectorAll('a[href="/ai/chat"]').forEach(link => {
        if (link.closest('#aiChatPopup')) return;
        link.addEventListener('click', (e) => {
            if (document.getElementById('aiChatPopup') && !e.ctrlKey && !e.metaKey && e.button === 0) {
                e.preventDefault();
                toggleAiWidget(true);
            }
        });
    });

    // Nhấn phím Esc để đóng nhanh cửa sổ chat nhỏ
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            toggleAiWidget(false);
        }
    });
});
