document.addEventListener('DOMContentLoaded', function() {
    // Initialize the dashboard
    initAdminDashboard();
    initCreateUserModal();
	initEditUserModal(); 
	startSessionUpdater(); 
});

function initAdminDashboard() {
    console.log('Initializing admin dashboard...');

    // Menu toggle functionality
    const menuToggle = document.getElementById('menuToggle');
    const adminNav = document.getElementById('adminNav');
    if (menuToggle && adminNav) {
        menuToggle.addEventListener('click', function(e) {
            e.stopPropagation();
            adminNav.classList.toggle('show');
            document.body.classList.toggle('nav-open');
        });
        
        document.addEventListener('click', function(event) {
            if (adminNav.classList.contains('show') && !adminNav.contains(event.target) && event.target !== menuToggle) {
                adminNav.classList.remove('show');
                document.body.classList.remove('nav-open');
            }
        });
    }

    // User profile dropdown
    const userProfile = document.querySelector('.user-profile');
    const dropdownMenu = document.querySelector('.dropdown-menu');
    if (userProfile && dropdownMenu) {
        userProfile.addEventListener('click', function(e) {
            e.stopPropagation();
            dropdownMenu.classList.toggle('show');
        });
        
        document.addEventListener('click', function() {
            dropdownMenu.classList.remove('show');
        });
    }

    // Logout functionality
    const logoutLink = document.getElementById('logoutLink');
    if (logoutLink) {
        logoutLink.addEventListener('click', function(e) {
            e.preventDefault();
            sessionStorage.clear();
            window.location.href = 'LoginPage.html?logout=1';
        });
    }

    // Table switching functionality
    const viewUsersBtn = document.getElementById('viewUsersBtn');
    const trackActivityBtn = document.getElementById('trackActivityBtn');
    const usersTableSection = document.getElementById('usersTableSection');
    const activityTableSection = document.getElementById('activityTableSection');

    // View All Users button
    if (viewUsersBtn) {
        viewUsersBtn.addEventListener('click', function() {
            // Update button states
            viewUsersBtn.classList.remove('btn-secondary');
            viewUsersBtn.classList.add('btn-primary', 'active');
            trackActivityBtn.classList.remove('btn-primary', 'active');
            trackActivityBtn.classList.add('btn-secondary');
            
            // Show users table, hide activity table
            usersTableSection.style.display = 'block';
            activityTableSection.style.display = 'none';
            
            // Load users data
            loadUsersData();
        });
        
        // Load users on initial page load
        loadUsersData();
    }

    // Track User Activity button
    if (trackActivityBtn) {
        trackActivityBtn.addEventListener('click', function() {
            // Update button states
            trackActivityBtn.classList.remove('btn-secondary');
            trackActivityBtn.classList.add('btn-primary', 'active');
            viewUsersBtn.classList.remove('btn-primary', 'active');
            viewUsersBtn.classList.add('btn-secondary');
            
            // Show activity table, hide users table
            activityTableSection.style.display = 'block';
            usersTableSection.style.display = 'none';
            
            // Load activity data
            loadActivityData();
        });
    }

    // Analytics button functionality
    const analyticsBtn = document.getElementById('analyticsBtn');
    const analyticsSection = document.getElementById('analyticsSection');
    const refreshAnalyticsBtn = document.getElementById('refreshAnalyticsBtn');

    if (analyticsBtn && analyticsSection) {
        analyticsBtn.addEventListener('click', function() {
            // Update button states
            analyticsBtn.classList.remove('btn-info');
            analyticsBtn.classList.add('btn-primary', 'active');
            viewUsersBtn.classList.remove('btn-primary', 'active');
            viewUsersBtn.classList.add('btn-secondary');
            trackActivityBtn.classList.remove('btn-primary', 'active');
            trackActivityBtn.classList.add('btn-secondary');
            
            // Show analytics section, hide other tables
            analyticsSection.style.display = 'block';
            usersTableSection.style.display = 'none';
            activityTableSection.style.display = 'none';
            
            // Load analytics data
            loadAnalyticsData();
        });
    }

    if (refreshAnalyticsBtn) {
        refreshAnalyticsBtn.addEventListener('click', function() {
            loadAnalyticsData();
        });
    }

    // Modal functionality
    const modal = document.getElementById('userModal');
    const closeModalBtn = document.getElementById('closeModalBtn');
    const closeModalBtn2 = document.getElementById('closeModalBtn2');

    if (closeModalBtn && modal) {
        closeModalBtn.addEventListener('click', function() {
            modal.classList.remove('show');
        });
    }

    if (closeModalBtn2 && modal) {
        closeModalBtn2.addEventListener('click', function() {
            modal.classList.remove('show');
        });
    }

    window.addEventListener('click', function(event) {
        if (event.target === modal) {
            modal.classList.remove('show');
        }
    });

    // Tab functionality
    const tabButtons = document.querySelectorAll('.tab-btn');
    tabButtons.forEach(button => {
        button.addEventListener('click', function() {
            tabButtons.forEach(btn => btn.classList.remove('active'));
            this.classList.add('active');
        });
    });
}

// Session time updater - call this on page load
function startSessionUpdater() {
    console.log('Starting session updater...');

    // Update session time every 60 seconds
    const updateInterval = setInterval(() => {
        fetch('session/update')
            .then(response => {
                if (!response.ok) {
                    throw new Error('Network response was not ok');
                }
                return response.json();
            })
            .then(data => {
                console.log('Session updated:', data);
            })
            .catch(err => {
                console.log('Session update failed (user might be logged out):', err);
                // Stop the interval if user is logged out
                clearInterval(updateInterval);
            });
    }, 60000); // 60 seconds

    // Also update when the page becomes visible again
    document.addEventListener('visibilitychange', function() {
        if (!document.hidden) {
            fetch('session/update')
                .then(response => {
                    if (!response.ok) {
                        throw new Error('Network response was not ok');
                    }
                    return response.json();
                })
                .then(data => {
                    console.log('Session updated on visibility change:', data);
                })
                .catch(err => {
                    console.log('Session update failed:', err);
                });
        }
    });

    // Also update when the page gains focus
    window.addEventListener('focus', function() {
        fetch('session/update')
            .then(response => {
                if (!response.ok) {
                    throw new Error('Network response was not ok');
                }
                return response.json();
            })
            .then(data => {
                console.log('Session updated on focus:', data);
            })
            .catch(err => {
                console.log('Session update failed:', err);
            });
    });
}

// Analytics functions
function loadAnalyticsData() {
    console.log('Loading analytics data...');
    
    // Show loading state
    showAnalyticsLoading();
    
    // Fetch analytics data from server
    fetch('analytics')
        .then(response => {
            if (!response.ok) throw new Error('Network response was not ok');
            return response.json();
        })
        .then(analyticsData => {
            console.log('Analytics data loaded:', analyticsData);
            displayAnalytics(analyticsData);
        })
        .catch(err => {
            console.error("Error loading analytics:", err);
            showAnalyticsError();
        });
}

function showAnalyticsLoading() {
    const accessLevelsChart = document.getElementById('accessLevelsChart');
    if (accessLevelsChart) {
        accessLevelsChart.innerHTML = '<div class="loading">Loading analytics data...</div>';
    }
}

function showAnalyticsError() {
    const accessLevelsChart = document.getElementById('accessLevelsChart');
    if (accessLevelsChart) {
        accessLevelsChart.innerHTML = '<div style="text-align: center; color: #f44336;">Error loading analytics data</div>';
    }
}

function displayAnalytics(analyticsData) {
    // Display Access Levels
    displayAccessLevels(analyticsData.accessLevels);
    
    // Display User Progress
    displayUserProgress(analyticsData.userProgress);
    
    // Display Removed Accounts
    displayRemovedAccounts(analyticsData.removedAccounts);
}

function displayAccessLevels(accessLevels) {
    const chartContainer = document.getElementById('accessLevelsChart');
    if (!chartContainer) return;

    let chartHTML = '<div class="chart-bar">';
    
    // Calculate total for percentages
    const total = Object.values(accessLevels).reduce((sum, count) => sum + count, 0);
    
    // Create bars for each access level
    Object.entries(accessLevels).forEach(([level, count]) => {
        const percentage = total > 0 ? (count / total) * 100 : 0;
        const barHeight = Math.max(percentage * 1.5, 10); // Minimum height of 10%
        
        chartHTML += `
            <div class="bar-container">
                <div class="bar" style="height: ${barHeight}%"></div>
                <div class="bar-label">
                    <div>${level}</div>
                    <div style="font-weight: bold; margin-top: 5px;">${count}</div>
                    <div style="font-size: 10px; color: #999;">${percentage.toFixed(1)}%</div>
                </div>
            </div>
        `;
    });
    
    chartHTML += '</div>';
    chartContainer.innerHTML = chartHTML;
}

function displayUserProgress(userProgress) {
    // Display custodian progress
    if (userProgress.custodians) {
        document.getElementById('custodianLogins').textContent = userProgress.custodians.timeLogin || 0;
        document.getElementById('custodianTimeSpent').textContent = formatTimeSpent(userProgress.custodians.timeSpent || 0);
        document.getElementById('custodianLastAccess').textContent = 
            userProgress.custodians.lastAccessed ? 
            new Date(userProgress.custodians.lastAccessed).toLocaleDateString() : 'Never';
    }
    
    // Display admin progress
    if (userProgress.admins) {
        document.getElementById('adminLogins').textContent = userProgress.admins.timeLogin || 0;
        document.getElementById('adminTimeSpent').textContent = formatTimeSpent(userProgress.admins.timeSpent || 0);
        document.getElementById('adminLastAccess').textContent = 
            userProgress.admins.lastAccessed ? 
            new Date(userProgress.admins.lastAccessed).toLocaleDateString() : 'Never';
    }
}

function displayRemovedAccounts(removedAccounts) {
    document.getElementById('totalRemoved').textContent = removedAccounts.total || 0;
    document.getElementById('monthlyRemoved').textContent = removedAccounts.thisMonth || 0;
    document.getElementById('deactivatedAccounts').textContent = removedAccounts.deactivated || 0;
}

// Initialize create user modal
function initCreateUserModal() {
    const createUserBtn = document.getElementById('createUserBtn');
    const createUserModal = document.getElementById('createUserModal');
    const closeCreateModalBtn = document.getElementById('closeCreateModalBtn');
    const cancelCreateBtn = document.getElementById('cancelCreateBtn');
    const submitCreateBtn = document.getElementById('submitCreateBtn');
    const createUserForm = document.getElementById('createUserForm');

    console.log('Initializing create user modal...');
    console.log('Create User Button:', createUserBtn);
    console.log('Create User Modal:', createUserModal);

    if (createUserBtn && createUserModal) {
        createUserBtn.addEventListener('click', function() {
            console.log('Create User button clicked!');
            createUserForm.reset();
            createUserModal.classList.add('show');
        });
    } else {
        console.error('Create User button or modal not found!');
    }

    if (closeCreateModalBtn) {
        closeCreateModalBtn.addEventListener('click', function() {
            createUserModal.classList.remove('show');
        });
    }

    if (cancelCreateBtn) {
        cancelCreateBtn.addEventListener('click', function() {
            createUserModal.classList.remove('show');
        });
    }

    if (submitCreateBtn) {
        submitCreateBtn.addEventListener('click', function() {
            createUser();
        });
    }

    window.addEventListener('click', function(event) {
        if (event.target === createUserModal) {
            createUserModal.classList.remove('show');
        }
    });
}

// Create new user
function createUser() {
    const form = document.getElementById('createUserForm');
    const formData = new FormData(form);
    
    // Validate form
    if (!validateCreateForm(formData)) {
        return;
    }

    const submitBtn = document.getElementById('submitCreateBtn');
    const originalText = submitBtn.textContent;
    submitBtn.disabled = true;
    submitBtn.textContent = 'Creating...';

    console.log('Creating user with data:', Object.fromEntries(formData));

    // Convert FormData to regular object for JSON
    const data = {};
    for (let [key, value] of formData.entries()) {
        data[key] = value;
    }

    fetch('adminusers', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: new URLSearchParams(formData)
    })
    .then(async response => {
        console.log('Response status:', response.status, response.statusText);
        
        if (!response.ok) {
            // If response is not OK, try to read the error message
            const text = await response.text();
            let errorMsg = 'Server error: ' + response.status;
            try {
                const errorData = JSON.parse(text);
                errorMsg = errorData.error || errorMsg;
            } catch (e) {
                // If not JSON, use the text as is
                errorMsg = text || errorMsg;
            }
            throw new Error(errorMsg);
        }
        return response.json();
    })
    .then(data => {
        console.log('Create user success response:', data);
        if (data.success) {
            alert('User created successfully!');
            document.getElementById('createUserModal').classList.remove('show');
            loadUsersData(); // Refresh the users table
        } else {
            throw new Error(data.error || 'Unknown error occurred');
        }
    })
    .catch(err => {
        console.error('Error creating user:', err);
        alert('Error creating user: ' + err.message);
    })
    .finally(() => {
        submitBtn.disabled = false;
        submitBtn.textContent = originalText;
    });
}

// Validate create user form
function validateCreateForm(formData) {
    const password = formData.get('password');
    const email = formData.get('email');
    const username = formData.get('username');

    if (password.length < 6) {
        alert('Password must be at least 6 characters long');
        return false;
    }

    if (!validateEmail(email)) {
        alert('Please enter a valid email address');
        return false;
    }

    if (username.length < 3) {
        alert('Username must be at least 3 characters long');
        return false;
    }

    return true;
}

// Email validation
function validateEmail(email) {
    const re = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return re.test(email);
}

// Load all users from server
function loadUsersData() {
    const usersTableBody = document.getElementById('usersTableBody');
    usersTableBody.innerHTML = '<tr><td colspan="11" class="loading">Loading users data...</td></tr>';
    
    fetch('adminusers')
        .then(response => {
            if (!response.ok) throw new Error('Network response was not ok');
            return response.json();
        })
        .then(users => {
            console.log('Users loaded:', users);
            displayUsers(users);
        })
        .catch(err => {
            console.error("Error loading users:", err);
            usersTableBody.innerHTML = '<tr><td colspan="11" style="text-align: center; color: #f44336;">Error loading users data</td></tr>';
        });
}

// Display users in table
function displayUsers(users) {
    const tbody = document.getElementById('usersTableBody');
    if (!tbody) return;
    
    tbody.innerHTML = "";
    
    if (users.length === 0) {
        tbody.innerHTML = '<tr><td colspan="11" style="text-align: center;">No users found</td></tr>';
        return;
    }

    users.forEach(user => {
        const row = document.createElement('tr');
        
        row.innerHTML = `
            <td>${user.id || '-'}</td>
            <td>${user.firstname || '-'}</td>
            <td>${user.lastname || '-'}</td>
            <td>${user.username || '-'}</td>
            <td>${user.email || '-'}</td>
            <td>${user.role || '-'}</td>
            <td>${user.mobile || '-'}</td>
            <td>${user.parish || '-'}</td>
            <td>${user.nursery || '-'}</td>
            <td>${user.created_at ? new Date(user.created_at).toLocaleDateString() : '-'}</td>
            <td></td>
        `;
        
        // Add action buttons
        addActionButtons(user, row);
        
        tbody.appendChild(row);
    });
}

// Add action buttons to user table
function addActionButtons(user, row) {
    const actionCell = row.cells[10];
    
    const actionsDiv = document.createElement('div');
    actionsDiv.className = 'action-buttons';
    
    // View button
    const viewBtn = document.createElement('button');
    viewBtn.className = 'btn-icon view-user';
    viewBtn.setAttribute('data-userid', user.id);
    viewBtn.setAttribute('title', 'View Details');
    viewBtn.innerHTML = '<i class="fas fa-eye"></i>';
    
    // Edit button
    const editBtn = document.createElement('button');
    editBtn.className = 'btn-icon edit-user';
    editBtn.setAttribute('data-userid', user.id);
    editBtn.setAttribute('title', 'Edit User');
    editBtn.innerHTML = '<i class="fas fa-edit"></i>';
    
	// Deactivate/Activate button
	   const statusBtn = document.createElement('button');
	   statusBtn.className = `btn-icon ${user.status === 'active' ? 'deactivate-user' : 'activate-user'}`;
	   statusBtn.setAttribute('data-userid', user.id);
	   statusBtn.setAttribute('title', user.status === 'active' ? 'Deactivate User' : 'Activate User');
	   statusBtn.innerHTML = user.status === 'active' ? '<i class="fas fa-user-slash"></i>' : '<i class="fas fa-user-check"></i>';
    
    // Delete button
    const deleteBtn = document.createElement('button');
    deleteBtn.className = 'btn-icon delete-user';
    deleteBtn.setAttribute('data-userid', user.id);
    deleteBtn.setAttribute('title', 'Delete User');
    deleteBtn.innerHTML = '<i class="fas fa-trash"></i>';
    
    actionsDiv.appendChild(viewBtn);
    actionsDiv.appendChild(editBtn);
	actionsDiv.appendChild(statusBtn);
	actionsDiv.appendChild(deleteBtn);
    actionCell.appendChild(actionsDiv);
    
    // Add event listeners
    viewBtn.addEventListener('click', function() {
        viewUserDetails(user.id);
    });
    
    editBtn.addEventListener('click', function() {
        editUser(user.id);
    });
	
	statusBtn.addEventListener('click', function() {
	        if (user.status === 'active') {
	            deactivateUser(user.id);
	        } else {
	            activateUser(user.id);
	        }
	    });
    
    deleteBtn.addEventListener('click', function() {
        deleteUser(user.id);
    });
}

// Deactivate user
function deactivateUser(userId) {
    if (confirm('Are you sure you want to deactivate this user?')) {
        fetch(`adminusers?id=${userId}&action=deactivate`, {
            method: 'PUT'
        })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                alert('User deactivated successfully!');
                loadUsersData();
            } else {
                alert('Error: ' + data.error);
            }
        })
        .catch(err => {
            console.error('Error deactivating user:', err);
            alert('Error deactivating user');
        });
    }
}

// Activate user
function activateUser(userId) {
    if (confirm('Are you sure you want to activate this user?')) {
        fetch(`adminusers?id=${userId}&action=activate`, {
            method: 'PUT'
        })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                alert('User activated successfully!');
                loadUsersData();
            } else {
                alert('Error: ' + data.error);
            }
        })
        .catch(err => {
            console.error('Error activating user:', err);
            alert('Error activating user');
        });
    }
}

// Delete user
function deleteUser(userId) {
    if (confirm('Are you sure you want to delete this user? This action cannot be undone.')) {
        fetch(`adminusers?id=${userId}`, {
            method: 'DELETE'
        })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                alert('User deleted successfully!');
                loadUsersData();
            } else {
                alert('Error: ' + data.error);
            }
        })
        .catch(err => {
            console.error('Error deleting user:', err);
            alert('Error deleting user');
        });
    }
}

// Edit user function
function editUser(userId) {
    console.log('Loading user data for editing:', userId);
    
    // Show loading state
    const submitBtn = document.getElementById('submitEditBtn');
    submitBtn.disabled = true;
    submitBtn.textContent = 'Loading...';
    
    // Fetch user data
    fetch('adminusers')
        .then(response => response.json())
        .then(users => {
            const user = users.find(u => u.id == userId);
            if (user) {
                populateEditForm(user);
                document.getElementById('editUserModal').classList.add('show');
            } else {
                alert('User not found');
            }
        })
        .catch(err => {
            console.error("Error loading user data:", err);
            alert('Error loading user data');
        })
        .finally(() => {
            submitBtn.disabled = false;
            submitBtn.textContent = 'Update User';
        });
}

// Populate edit form with user data
function populateEditForm(user) {
    console.log('Populating form with user:', user);
    
    // Set all fields with proper fallbacks
    document.getElementById('edit-userid').value = user.id; 
    document.getElementById('edit-firstname').value = user.firstname || '';
    document.getElementById('edit-lastname').value = user.lastname || '';
    document.getElementById('edit-username').value = user.username || '';
    document.getElementById('edit-email').value = user.email || '';
    document.getElementById('edit-role').value = user.role || 'Custodian';
    document.getElementById('edit-mobile').value = user.mobile || '';
    document.getElementById('edit-parish').value = user.parish || '';
    document.getElementById('edit-nursery').value = user.nursery || '';
    
    // Clear password fields
    document.getElementById('edit-password').value = '';
    document.getElementById('edit-confirm-password').value = '';
    
    console.log('Form populated successfully, User ID set to:', user.id);
}

// Initialize edit user modal
function initEditUserModal() {
    const editUserModal = document.getElementById('editUserModal');
    const closeEditModalBtn = document.getElementById('closeEditModalBtn');
    const cancelEditBtn = document.getElementById('cancelEditBtn');
    const submitEditBtn = document.getElementById('submitEditBtn');

    console.log('Initializing edit user modal...');

    if (closeEditModalBtn) {
        closeEditModalBtn.addEventListener('click', function() {
            editUserModal.classList.remove('show');
        });
    }

    if (cancelEditBtn) {
        cancelEditBtn.addEventListener('click', function() {
            editUserModal.classList.remove('show');
        });
    }

    if (submitEditBtn) {
        submitEditBtn.addEventListener('click', function() {
            updateUser();
        });
    }

    window.addEventListener('click', function(event) {
        if (event.target === editUserModal) {
            editUserModal.classList.remove('show');
        }
    });
    
    // Add password confirmation validation
    const passwordField = document.getElementById('edit-password');
    const confirmPasswordField = document.getElementById('edit-confirm-password');
    
    if (passwordField && confirmPasswordField) {
        confirmPasswordField.addEventListener('input', function() {
            validatePasswordMatch();
        });
    }
}

// Validate password match
function validatePasswordMatch() {
    const password = document.getElementById('edit-password').value;
    const confirmPassword = document.getElementById('edit-confirm-password').value;
    const confirmField = document.getElementById('edit-confirm-password');
    
    if (password && confirmPassword && password !== confirmPassword) {
        confirmField.style.borderColor = '#f44336';
        return false;
    } else {
        confirmField.style.borderColor = '#ddd';
        return true;
    }
}


// FINAL FIX - Update user data function
function updateUser() {
    console.log('=== UPDATE USER START ===');
    
    // Get the user ID directly from the hidden field
    const userId = document.getElementById('edit-userid').value;
    
    console.log('User ID from form:', userId);
    
    if (!userId) {
        alert('User ID not found. Please try editing the user again.');
        return;
    }

    const submitBtn = document.getElementById('submitEditBtn');
    const originalText = submitBtn.textContent;
    submitBtn.disabled = true;
    submitBtn.textContent = 'Updating...';

    // Get ALL form values directly
    const formData = {
        id: userId,
        firstname: document.getElementById('edit-firstname').value.trim(),
        lastname: document.getElementById('edit-lastname').value.trim(),
        username: document.getElementById('edit-username').value.trim(),
        email: document.getElementById('edit-email').value.trim(),
        role: document.getElementById('edit-role').value,
        mobile: document.getElementById('edit-mobile').value.trim(),
        parish: document.getElementById('edit-parish').value,
        nursery: document.getElementById('edit-nursery').value,
        password: document.getElementById('edit-password').value,
        confirmPassword: document.getElementById('edit-confirm-password').value
    };

    console.log('Form data collected:', formData);

    // Validate password match if password is provided
    if (formData.password && formData.password !== formData.confirmPassword) {
        alert('Passwords do not match!');
        submitBtn.disabled = false;
        submitBtn.textContent = originalText;
        return;
    }

    // CRITICAL FIX: Use different approach for PUT request
    const queryParams = new URLSearchParams();
    queryParams.append('id', formData.id);
    queryParams.append('firstname', formData.firstname);
    queryParams.append('lastname', formData.lastname);
    queryParams.append('username', formData.username);
    queryParams.append('email', formData.email);
    queryParams.append('role', formData.role);
    
    if (formData.mobile) queryParams.append('mobile', formData.mobile);
    if (formData.parish) queryParams.append('parish', formData.parish);
    if (formData.nursery) queryParams.append('nursery', formData.nursery);
    
    // Only include password if provided and not empty
    if (formData.password && formData.password.length > 0) {
        if (formData.password.length < 6) {
            alert('Password must be at least 6 characters long');
            submitBtn.disabled = false;
            submitBtn.textContent = originalText;
            return;
        }
        queryParams.append('password', formData.password);
        console.log('Password will be updated');
    }

    console.log('Final query parameters:', queryParams.toString());

    // CRITICAL FIX: Use query parameters in URL for PUT request
    fetch(`adminusers?${queryParams.toString()}`, {
        method: 'PUT',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        }
    })
    .then(async response => {
        const responseText = await response.text();
        console.log('Raw server response:', responseText);
        console.log('Response status:', response.status);

        if (!response.ok) {
            let errorMsg = `Server error: ${response.status}`;
            try {
                const errorData = JSON.parse(responseText);
                errorMsg = errorData.error || errorMsg;
            } catch (e) {
                errorMsg = responseText || errorMsg;
            }
            throw new Error(errorMsg);
        }

        try {
            return JSON.parse(responseText);
        } catch (e) {
            throw new Error('Invalid JSON response from server');
        }
    })
    .then(data => {
        console.log('Parsed response data:', data);
        
        if (data && data.success) {
            alert('User updated successfully!');
            document.getElementById('editUserModal').classList.remove('show');
            // Clear password fields
            document.getElementById('edit-password').value = '';
            document.getElementById('edit-confirm-password').value = '';
            loadUsersData(); // Refresh the users table
        } else {
            throw new Error(data?.error || 'Update failed - no success flag received');
        }
    })
    .catch(err => {
        console.error('Error updating user:', err);
        alert('Error updating user: ' + err.message);
    })
    .finally(() => {
        submitBtn.disabled = false;
        submitBtn.textContent = originalText;
        console.log('=== UPDATE USER END ===');
    });
}


// Validate edit user form
function validateEditForm(formData, currentUser) {
    const password = formData.get('password');
    const confirmPassword = formData.get('confirmPassword');
    const email = formData.get('email') || currentUser.email;
    const username = formData.get('username') || currentUser.username;

    // Validate password only if provided
    if (password) {
        if (password.length < 6) {
            alert('Password must be at least 6 characters long');
            return false;
        }
        
        if (password !== confirmPassword) {
            alert('Passwords do not match');
            return false;
        }
    }

    // Validate email
    if (!validateEmail(email)) {
        alert('Please enter a valid email address');
        return false;
    }

    // Validate username
    if (username.length < 3) {
        alert('Username must be at least 3 characters long');
        return false;
    }

    return true;
}

// Load user activities
function loadActivityData() {
    const activityTableBody = document.getElementById('activityTableBody');
    activityTableBody.innerHTML = '<tr><td colspan="6" class="loading">Loading activity data...</td></tr>';
    
    fetch('adminactivity')
        .then(response => {
            if (!response.ok) throw new Error('Network response was not ok');
            return response.json();
        })
        .then(activities => {
            console.log('Activities loaded:', activities);
            displayActivities(activities);
        })
        .catch(err => {
            console.error("Error loading activities:", err);
            activityTableBody.innerHTML = '<tr><td colspan="6" style="text-align: center; color: #f44336;">Error loading activity data</td></tr>';
        });
}

// Display activities in table
function displayActivities(activities) {
    const tbody = document.getElementById('activityTableBody');
    if (!tbody) return;
    
    tbody.innerHTML = "";
    
    if (activities.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6" style="text-align: center;">No activity logs found</td></tr>';
        return;
    }

    activities.forEach(activity => {
        const row = document.createElement('tr');
        
        // Format time spent
        const timeSpent = activity.time_spent_seconds ? 
            formatTimeSpent(activity.time_spent_seconds) : '0m';
        
        // Determine status based on action
        const status = activity.action === 'login' ? 'Active' : 'Inactive';
        
        row.innerHTML = `
            <td>${activity.activity_id || '-'}</td>
            <td>${activity.user_id || '-'}</td>
            <td>${activity.login_time ? new Date(activity.login_time).toLocaleString() : 'Never'}</td>
            <td>${timeSpent}</td>
            <td>${activity.action || '-'}</td>
            <td><span class="status ${status.toLowerCase()}">${status}</span></td>
        `;
        tbody.appendChild(row);
    });
}

// Format time spent in seconds to readable format
function formatTimeSpent(seconds) {
    if (!seconds || seconds < 0) return '0m';
    
    // Ensure seconds is a number and not negative
    seconds = Math.max(0, parseInt(seconds));
    
    const hours = Math.floor(seconds / 3600);
    const minutes = Math.floor((seconds % 3600) / 60);
    
    if (hours > 0) {
        return `${hours}h ${minutes}m`;
    } else {
        return `${minutes}m`;
    }
}

// View user details in modal
function viewUserDetails(userId) {
    fetch('adminusers')
        .then(response => response.json())
        .then(users => {
            const user = users.find(u => u.id == userId);
            if (user) {
                // Populate modal with user details
                document.getElementById('detail-id').textContent = user.id || '-';
                document.getElementById('detail-firstname').textContent = user.firstname || '-';
                document.getElementById('detail-lastname').textContent = user.lastname || '-';
                document.getElementById('detail-username').textContent = user.username || '-';
                document.getElementById('detail-email').textContent = user.email || '-';
                document.getElementById('detail-role').textContent = user.role || '-';
                document.getElementById('detail-mobile').textContent = user.mobile || '-';
                document.getElementById('detail-parish').textContent = user.parish || '-';
                document.getElementById('detail-nursery').textContent = user.nursery || '-';
                document.getElementById('detail-created').textContent = 
                    user.created_at ? new Date(user.created_at).toLocaleDateString() : '-';
                
                // Show modal
                document.getElementById('userModal').classList.add('show');
            }
        })
        .catch(err => {
            console.error("Error loading user details:", err);
            alert('Error loading user details');
        });
}