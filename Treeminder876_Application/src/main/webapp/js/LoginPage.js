// Pre-set administrator credentials
//const adminCredentials = {
 //   username: "admin",
  //  password: "admin123"
//};

// Notification System
class NotificationSystem {
    constructor() {
        this.container = document.getElementById('notificationContainer');
        this.notifications = new Set();
    }

    show(title, message, type = 'info', duration = 5000) {
        const notification = this.createNotification(title, message, type);
        this.container.appendChild(notification);
        this.notifications.add(notification);

        // Trigger animation
        setTimeout(() => {
            notification.classList.add('show');
        }, 10);

        // Auto remove after duration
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

        // Add close button event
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

    clearAll() {
        this.notifications.forEach(notification => {
            this.remove(notification);
        });
    }

    // Convenience methods
    success(message, title = 'Success', duration = 5000) {
        return this.show(title, message, 'success', duration);
    }

    error(message, title = 'Error', duration = 5000) {
        return this.show(title, message, 'error', duration);
    }

    warning(message, title = 'Warning', duration = 5000) {
        return this.show(title, message, 'warning', duration);
    }

    info(message, title = 'Information', duration = 5000) {
        return this.show(title, message, 'info', duration);
    }
}

// Initialize notification system
const notifications = new NotificationSystem();

document.addEventListener('DOMContentLoaded', function () {
    console.log('Login page loaded - form will submit naturally to servlet');
    
    // Password toggle only
    const togglePassword = document.getElementById('togglePassword');
    const passwordInput = document.getElementById('password');
    if (togglePassword && passwordInput) {
        togglePassword.addEventListener('click', function () {
            const type = passwordInput.getAttribute('type') === 'password' ? 'text' : 'password';
            passwordInput.setAttribute('type', type);
            this.classList.toggle('fa-eye');
            this.classList.toggle('fa-eye-slash');
        });
    }

    // Show error message if present in URL
    const urlParams = new URLSearchParams(window.location.search);
    if (urlParams.has('error')) {
        const errorDiv = document.getElementById('errorMessage');
        if (errorDiv) {
            errorDiv.style.display = 'block';
            errorDiv.textContent = 'Invalid username or password';
        }
        // Also show notification
        notifications.error('Invalid username or password. Please try again.', 'Login Failed');
    }
    
    if (urlParams.has('success')) {
        notifications.success('Registration successful! Please login with your credentials.', 'Registration Complete');
    }
    
    if (urlParams.has('logout')) {
        notifications.info('You have been logged out successfully.', 'Logged Out');
    }

    // Handle form submission for client-side validation
    const loginForm = document.querySelector('.login-form');
    if (loginForm) {
        loginForm.addEventListener('submit', function(e) {
            const username = document.getElementById('username').value.trim();
            const password = document.getElementById('password').value.trim();
            
            // Basic client-side validation
            if (!username || !password) {
                e.preventDefault();
                notifications.error('Please fill in all required fields.', 'Missing Information');
                return;
            }
            
            // Show loading state
            const submitBtn = this.querySelector('.login-btn');
            const originalText = submitBtn.innerHTML;
            submitBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Logging in...';
            submitBtn.disabled = true;
            
            // Re-enable after 3 seconds if still on page (fallback)
            setTimeout(() => {
                submitBtn.innerHTML = originalText;
                submitBtn.disabled = false;
            }, 3000);
        });
    }

   
});

// Global function to show notifications from other scripts
window.Notification = function(message, type = 'info', title = '', duration = 5000) {
    const actualTitle = title || (type === 'success' ? 'Success' : 
                                type === 'error' ? 'Error' :
                                type === 'warning' ? 'Warning' : 'Information');
    notifications.show(actualTitle, message, type, duration);
};

// Global convenience functions
window.showSuccessNotification = function(message, title = 'Success', duration = 5000) {
    notifications.success(message, title, duration);
};

window.showErrorNotification = function(message, title = 'Error', duration = 5000) {
    notifications.error(message, title, duration);
};

window.showInfoNotification = function(message, title = 'Information', duration = 5000) {
    notifications.info(message, title, duration);
};

window.showWarningNotification = function(message, title = 'Warning', duration = 5000) {
    notifications.warning(message, title, duration);
};