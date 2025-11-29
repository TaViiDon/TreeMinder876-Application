document.addEventListener('DOMContentLoaded', function () {
    // Initialize notification system
    window.Notification = new NotificationSystem();
    
    const form = document.getElementById('resetPasswordForm');
    const newPasswordInput = document.getElementById('newPassword');
    const confirmPasswordInput = document.getElementById('confirmPassword');
    const passwordMatch = document.getElementById('passwordMatch');

    // Remove URL parameters to prevent passwords in URL
    if (window.location.search) {
        // Clear the URL parameters without reloading the page
        const newUrl = window.location.origin + window.location.pathname;
        window.history.replaceState({}, document.title, newUrl);
    }

    // Password matching validation
    confirmPasswordInput.addEventListener('input', function () {
        validatePasswordMatch();
    });

    newPasswordInput.addEventListener('input', function () {
        validatePasswordMatch();
    });

    function validatePasswordMatch() {
        const newPassword = newPasswordInput.value;
        const confirmPassword = confirmPasswordInput.value;
        
        if (confirmPassword.length > 0 && newPassword !== confirmPassword) {
            passwordMatch.style.display = 'block';
        } else {
            passwordMatch.style.display = 'none';
        }
    }

    form.addEventListener('submit', function (e) {
        e.preventDefault();
        resetPassword();
    });
    
    console.log('Forgot Password page loaded successfully');
});

function togglePassword(inputId, icon) {
    const input = document.getElementById(inputId);
    const type = input.getAttribute('type') === 'password' ? 'text' : 'password';
    input.setAttribute('type', type);
    icon.classList.toggle('fa-eye');
    icon.classList.toggle('fa-eye-slash');
}

function resetPassword() {
    const email = document.getElementById('email').value.trim();
    const newPassword = document.getElementById('newPassword').value;
    const confirmPassword = document.getElementById('confirmPassword').value;
    
    console.log('Reset password attempt for email:', email);
    
    // Validation
    if (!email) {
        showErrorNotification('Please enter your email address.');
        return;
    }
    
    if (!isValidEmail(email)) {
        showErrorNotification('Please enter a valid email address.');
        return;
    }
    
    if (!newPassword || !confirmPassword) {
        showErrorNotification('Please fill in all password fields.');
        return;
    }
    
    if (newPassword.length < 6) {
        showErrorNotification('Password must be at least 6 characters long.');
        return;
    }
    
    if (newPassword !== confirmPassword) {
        showErrorNotification('Passwords do not match.');
        return;
    }
    
    const btn = document.querySelector('#resetPasswordForm .login-btn');
    const originalText = btn.innerHTML;
    btn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Resetting...';
    btn.disabled = true;
    
    console.log('Sending request to servlet...');
    
    // Call the servlet to reset password
    fetch('forgot-password', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: `email=${encodeURIComponent(email)}&newPassword=${encodeURIComponent(newPassword)}&action=resetPassword`
    })
    .then(response => {
        console.log('Response status:', response.status);
        console.log('Response ok:', response.ok);
        if (!response.ok) {
            throw new Error('Network response was not ok: ' + response.status);
        }
        return response.json();
    })
    .then(data => {
        console.log('Response data:', data);
        if (data.success) {
            // Show success message and hide form
            document.getElementById('resetPasswordForm').style.display = 'none';
            document.getElementById('successMessage').style.display = 'block';
            showSuccessNotification('Password reset successfully! You can now login with your new password.');
            console.log('Password reset successful');
            
            // Clear form fields
            document.getElementById('email').value = '';
            document.getElementById('newPassword').value = '';
            document.getElementById('confirmPassword').value = '';
        } else {
            const errorMessage = data.message || 'Failed to reset password.';
            showErrorNotification(errorMessage);
            console.error('Password reset failed:', errorMessage);
        }
    })
    .catch(error => {
        console.error('Network error:', error);
        showErrorNotification('Network error. Please check console for details and try again.');
    })
    .finally(() => {
        btn.innerHTML = originalText;
        btn.disabled = false;
    });
}

function isValidEmail(email) {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return emailRegex.test(email);
}

// Notification System
class NotificationSystem {
    constructor() {
        this.container = document.getElementById('notificationContainer');
        if (!this.container) {
            this.container = document.createElement('div');
            this.container.id = 'notificationContainer';
            this.container.className = 'notification-container';
            document.body.appendChild(this.container);
        }
        this.notifications = new Set();
    }

    show(title, message, type = 'info', duration = 5000) {
        const notification = this.createNotification(title, message, type);
        this.container.appendChild(notification);
        this.notifications.add(notification);

        setTimeout(() => {
            notification.classList.add('show');
        }, 10);

        if (duration > 0) {
            setTimeout(() => {
                this.remove(notification);
            }, duration);
        }

        return notification;
    }

    createNotification(title, message, type) {
        const notification = document.createElement('div');
        notification.className = `notification ${type}`;
        
        const icons = {
            success: 'fas fa-check-circle',
            error: 'fas fa-exclamation-circle',
            warning: 'fas fa-exclamation-triangle',
            info: 'fas fa-info-circle'
        };

        notification.innerHTML = `
            <div class="notification-icon">
                <i class="${icons[type] || icons.info}"></i>
            </div>
            <div class="notification-content">
                <div class="notification-title">${title}</div>
                <div class="notification-message">${message}</div>
            </div>
            <button class="notification-close">
                <i class="fas fa-times"></i>
            </button>
        `;

        const closeBtn = notification.querySelector('.notification-close');
        closeBtn.addEventListener('click', () => {
            this.remove(notification);
        });

        return notification;
    }

    remove(notification) {
        if (!this.notifications.has(notification)) return;

        notification.classList.remove('show');
        notification.classList.add('hiding');

        setTimeout(() => {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
            this.notifications.delete(notification);
        }, 400);
    }

    success(message, title = 'Success', duration = 5000) {
        return this.show(title, message, 'success', duration);
    }

    error(message, title = 'Error', duration = 5000) {
        return this.show(title, message, 'error', duration);
    }
}

const notifications = new NotificationSystem();

function showSuccessNotification(message) {
    notifications.success(message);
}

function showErrorNotification(message) {
    notifications.error(message);
}