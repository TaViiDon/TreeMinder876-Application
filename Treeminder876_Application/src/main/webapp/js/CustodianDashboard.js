// Custodian Dashboard JavaScript
class CustodianDashboard {
    constructor() {
        console.log('CustodianDashboard constructor called');
        this.currentUser = null;
        this.plants = [];
        this.tasks = [];
        this.currentPlantId = null;
        this.map = null;
        
        this.initialize();
    }

    initialize() {
        console.log('Starting dashboard initialization...');
        
        // First, check server session and initialize sessionStorage
        this.initializeSession().then(success => {
            if (success) {
                console.log('Session initialized successfully, continuing dashboard setup');
                this.loadUserData();
                
                // Delay event listener setup to ensure DOM is fully loaded
                setTimeout(() => {
                    console.log('Starting delayed initialization...');
                    this.setupEventListeners();
                    this.loadPlants();
                    this.loadTasks();
                    this.setCurrentDate();
                    this.loadProfilePicture(); // Load profile picture from server
                    console.log('Custodian Dashboard initialized successfully');
                }, 300);
            } else {
                console.log('Session initialization failed, stopping dashboard');
            }
        }).catch(error => {
            console.error('Error during session initialization:', error);
            this.redirectToLogin();
        });
    }

    async initializeSession() {
        try {
            console.log('Initializing session from server...');
            const response = await fetch('session/init', {
                method: 'GET',
                credentials: 'include'
            });
            
            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }
            
            const sessionData = await response.json();
            console.log('Session data from server:', sessionData);
            
            if (sessionData.isLoggedIn && sessionData.role === 'custodian') {
                // Store session data in sessionStorage
                sessionStorage.setItem('isLoggedIn', 'true');
                sessionStorage.setItem('userId', sessionData.userId);
                sessionStorage.setItem('username', sessionData.username);
                sessionStorage.setItem('firstname', sessionData.firstname);
                sessionStorage.setItem('lastname', sessionData.lastname);
                sessionStorage.setItem('role', sessionData.role);
                sessionStorage.setItem('email', sessionData.email);
                sessionStorage.setItem('profilePicture', sessionData.profilePicture || '');
                return true;
            } else {
                this.redirectToLogin();
                return false;
            }
        } catch (error) {
            console.error('Error initializing session:', error);
            this.redirectToLogin();
            return false;
        }
    }

    redirectToLogin() {
        console.log('Redirecting to login page...');
        //this.showNotification('Please login to continue', 'error');
        
        setTimeout(() => {
            window.location.href = 'LoginPage.html';
        }, 1000);
    }

    setupEventListeners() {
        console.log('Setting up event listeners...');
        
        // Test if key elements exist
        const keyElements = [
            'dashboardBtn', 'plantsBtn', 'addPlantBtn', 'maintenanceBtn', 'profileNavBtn',
            'closePlantModal', 'closeDetailsModal', 'closeMaintenanceModal', 'closeProfileModal',
            'addPlantForm', 'createTaskForm', 'cancelPlantBtn', 'closeDetailsBtn', 'closeProfileBtn',
            'deletePlantBtn', 'changePictureBtn', 'profilePicture', 'viewAllPlantsBtn', 'viewAllTasksBtn',
            'logoutLink', 'profileBtn'
        ];
        
        // Log which elements are found
        keyElements.forEach(id => {
            const element = document.getElementById(id);
            console.log(`${id}:`, element ? 'FOUND' : 'MISSING');
        });

        // Bottom navigation with null checks
        this.addEventListenerSafe('dashboardBtn', 'click', () => this.showDashboard());
        this.addEventListenerSafe('plantsBtn', 'click', () => this.showPlants());
        this.addEventListenerSafe('addPlantBtn', 'click', () => this.showAddPlantModal());
        this.addEventListenerSafe('maintenanceBtn', 'click', () => this.showMaintenanceModal());
        this.addEventListenerSafe('profileNavBtn', 'click', () => this.showProfileModal());

        // Modal close buttons
        this.addEventListenerSafe('closePlantModal', 'click', () => this.hideAddPlantModal());
        this.addEventListenerSafe('closeDetailsModal', 'click', () => this.hidePlantDetailsModal());
        this.addEventListenerSafe('closeMaintenanceModal', 'click', () => this.hideMaintenanceModal());
        this.addEventListenerSafe('closeProfileModal', 'click', () => this.hideProfileModal());

        // Form submissions
        this.addEventListenerSafe('addPlantForm', 'submit', (e) => this.handleAddPlant(e));
        this.addEventListenerSafe('createTaskForm', 'submit', (e) => this.handleCreateTask(e));

        // Cancel buttons
        this.addEventListenerSafe('cancelPlantBtn', 'click', () => this.hideAddPlantModal());
        this.addEventListenerSafe('closeDetailsBtn', 'click', () => this.hidePlantDetailsModal());
        this.addEventListenerSafe('closeProfileBtn', 'click', () => this.hideProfileModal());

        // Delete plant
        this.addEventListenerSafe('deletePlantBtn', 'click', () => this.deletePlant());

        // Profile picture
        this.addEventListenerSafe('changePictureBtn', 'click', () => this.triggerProfilePictureUpload());
        this.addEventListenerSafe('profilePicture', 'change', (e) => this.handleProfilePictureChange(e));

        // View all buttons
        this.addEventListenerSafe('viewAllPlantsBtn', 'click', () => this.showAllPlants());
        this.addEventListenerSafe('viewAllTasksBtn', 'click', () => this.showAllTasks());

        // Maintenance tabs
        const tabButtons = document.querySelectorAll('.tab-btn');
        if (tabButtons.length > 0) {
            tabButtons.forEach(btn => {
                btn.addEventListener('click', (e) => this.switchMaintenanceTab(e));
            });
            console.log('Maintenance tabs setup:', tabButtons.length, 'tabs found');
        } else {
            console.log('No maintenance tabs found');
        }

        // User profile dropdown
        const userProfile = document.querySelector('.user-profile');
        const dropdownMenu = document.querySelector('.dropdown-menu');
        
        if (userProfile && dropdownMenu) {
            userProfile.addEventListener('click', (e) => {
                e.stopPropagation();
                dropdownMenu.classList.toggle('show');
            });

            document.addEventListener('click', () => {
                dropdownMenu.classList.remove('show');
            });
            console.log('User profile dropdown setup');
        } else {
            console.log('User profile dropdown elements not found');
        }

        this.addEventListenerSafe('logoutLink', 'click', (e) => {
            e.preventDefault();
            this.logout();
        });

        // Profile button in dropdown
        this.addEventListenerSafe('profileBtn', 'click', (e) => {
            e.preventDefault();
            this.showProfileModal();
            const dropdownMenu = document.querySelector('.dropdown-menu');
            if (dropdownMenu) dropdownMenu.classList.remove('show');
        });

        // Close modals when clicking outside
        const modals = document.querySelectorAll('.modal');
        if (modals.length > 0) {
            modals.forEach(modal => {
                modal.addEventListener('click', (e) => {
                    if (e.target === modal) {
                        this.hideAllModals();
                    }
                });
            });
            console.log('Modal outside click handlers setup:', modals.length, 'modals found');
        } else {
            console.log('No modals found for outside click handling');
        }

        // Image capture for geolocation
        this.addEventListenerSafe('plantImage', 'change', (e) => this.handleImageCapture(e));

        console.log('Event listeners setup completed');
    }

    // Safe event listener helper method
    addEventListenerSafe(elementId, eventType, handler) {
        const element = document.getElementById(elementId);
        if (element) {
            element.addEventListener(eventType, handler);
        } else {
            console.warn(`Element with id '${elementId}' not found for event '${eventType}'`);
        }
    }

    loadUserData() {
        console.log('Loading user data...');
        const userId = sessionStorage.getItem('userId');
        const firstname = sessionStorage.getItem('firstname');
        const lastname = sessionStorage.getItem('lastname');
        const username = sessionStorage.getItem('username');
        const email = sessionStorage.getItem('email');
        const profilePicture = sessionStorage.getItem('profilePicture');

        console.log('User data from session:', { userId, firstname, lastname, username, profilePicture });

        this.currentUser = {
            id: userId,
            firstname: firstname,
            lastname: lastname,
            username: username,
            email: email,
            profilePicture: profilePicture
        };

        // Update UI with user data
        this.updateElementText('userDisplayName', `${firstname} ${lastname}`);
        this.updateElementText('userGreeting', `${firstname} ${lastname}`);
        
        // Profile modal
        this.updateElementText('profileFirstName', firstname);
        this.updateElementText('profileLastName', lastname);
        this.updateElementText('profileUsername', username);
        this.updateElementText('profileEmail', email);
        
        // Update profile picture UI
        this.updateProfilePictureUI();

        console.log('User data loaded successfully');
    }

    // Load profile picture from server
    async loadProfilePicture() {
        try {
            console.log('Loading profile picture from server...');
            const response = await fetch('custodian/profile-picture', {
                method: 'GET',
                credentials: 'include'
            });
            
            if (response.ok) {
                const data = await response.json();
                if (data.profilePicture) {
                    console.log('Profile picture loaded from server:', data.profilePicture);
                    sessionStorage.setItem('profilePicture', data.profilePicture);
                    this.updateProfilePictureUI();
                } else {
                    console.log('No profile picture found on server');
                }
            } else {
                console.warn('Failed to load profile picture from server');
            }
        } catch (error) {
            console.error('Error loading profile picture:', error);
        }
    }

    // Update profile picture across the UI
    updateProfilePictureUI() {
        const profilePicture = sessionStorage.getItem('profilePicture');
        console.log('Updating profile picture UI with:', profilePicture);

        // Get user initials for fallback
        const firstname = sessionStorage.getItem('firstname') || '';
        const lastname = sessionStorage.getItem('lastname') || '';
        const initials = (firstname.charAt(0) + lastname.charAt(0)).toUpperCase() || 'U';

        // Update dashboard header avatar
        const headerAvatar = document.getElementById('userAvatar');
        if (headerAvatar) {
            if (profilePicture && profilePicture !== 'null' && profilePicture !== '') {
                headerAvatar.innerHTML = `<img src="${profilePicture}" alt="Profile" style="width: 100%; height: 100%; border-radius: 50%; object-fit: cover;">`;
            } else {
                headerAvatar.innerHTML = `<div class="avatar-with-initials">${initials}</div>`;
            }
        }

        // Update profile modal avatar
        const modalAvatar = document.getElementById('currentAvatar');
        if (modalAvatar) {
            if (profilePicture && profilePicture !== 'null' && profilePicture !== '') {
                modalAvatar.innerHTML = `<img src="${profilePicture}" alt="Profile" style="width: 100px; height: 100px; border-radius: 50%; object-fit: cover;">`;
            } else {
                modalAvatar.innerHTML = `<div class="large-avatar-initials">${initials}</div>`;
            }
        }

        console.log('Profile picture UI updated');
    }

    // Safe element text update helper
    updateElementText(elementId, text) {
        const element = document.getElementById(elementId);
        if (element) {
            element.textContent = text;
        } else {
            console.warn(`Element with id '${elementId}' not found for text update`);
        }
    }

    async loadPlants() {
        try {
            console.log('Loading plants...');
            const response = await fetch('custodian/plants', {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json'
                },
                credentials: 'include'
            });
            
            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }
            
            this.plants = await response.json();
            console.log('Plants loaded:', this.plants.length);
            this.updatePlantsUI();
            this.updateStats();
        } catch (error) {
            //console.error('Error loading plants:', error);
            //this.showNotification('Error loading plants: ' + error.message, 'error');
        }
    }

	// loadTasks method for maintainance
	async loadTasks() {
	    try {
	        console.log('Loading tasks...');
	        const response = await fetch('custodian/maintenance', {
	            method: 'GET',
	            headers: {
	                'Content-Type': 'application/json'
	            },
	            credentials: 'include'
	        });

	        if (!response.ok) {
	            throw new Error(`HTTP error! status: ${response.status}`);
	        }
	        
	        const tasks = await response.json();
	        console.log('Tasks loaded from server:', tasks);
	        
	        // Make sure tasks is an array
	        if (Array.isArray(tasks)) {
	            // Enrich tasks with plant names
	            this.tasks = await this.enrichTasksWithPlantNames(tasks);
	            console.log('Tasks processed successfully:', this.tasks.length);
	            
	            // Debug: log task structure
	            if (this.tasks.length > 0) {
	                console.log('Sample task structure:', JSON.stringify(this.tasks[0], null, 2));
	            }
	        } else {
	            console.error('Tasks response is not an array:', tasks);
	            this.tasks = [];
	        }
	        
	        this.updateTasksUI();
	        this.updateStats();
	        
	        // Check for due tasks notifications
	        this.checkDueTasksNotifications();
	        
	    } catch (error) {
	        console.error('Error loading tasks:', error);
	        this.tasks = [];
	        this.updateTasksUI();
	        this.updateStats();
	    }
	}
	
	// method to check for due tasks and show notifications
	checkDueTasksNotifications() {
	    if (!this.tasks || this.tasks.length === 0) return;
	    
	    const today = new Date();
	    today.setHours(0, 0, 0, 0);
	    
	    const dueTasks = this.tasks.filter(task => {
	        if (task.status !== 'pending') return false;
	        
	        const taskDate = new Date(task.scheduledDate);
	        taskDate.setHours(0, 0, 0, 0);
	        
	        // Tasks due today or overdue
	        return taskDate <= today;
	    });
	    
	    if (dueTasks.length > 0) {
	        const plantNames = dueTasks.map(task => task.plant_name).join(', ');
	        this.showNotification(
	            `You have ${dueTasks.length} maintenance task(s) due today for: ${plantNames}`,
	            'error'
	        );
	    }
	    
	    // Also check for tasks due tomorrow
	    const tomorrow = new Date(today);
	    tomorrow.setDate(tomorrow.getDate() + 1);
	    
	    const upcomingTasks = this.tasks.filter(task => {
	        if (task.status !== 'pending') return false;
	        
	        const taskDate = new Date(task.scheduledDate);
	        taskDate.setHours(0, 0, 0, 0);
	        
	        return taskDate.getTime() === tomorrow.getTime();
	    });
	    
	    if (upcomingTasks.length > 0) {
	        const plantNames = upcomingTasks.map(task => task.plant_name).join(', ');
	        this.showNotification(
	            `Reminder: ${upcomingTasks.length} maintenance task(s) due tomorrow for: ${plantNames}`,
	            'info'
	        );
	    }
	}

	// Add this method to enrich tasks with plant names
	async enrichTasksWithPlantNames(tasks) {
	    if (!tasks || tasks.length === 0) return tasks;
	    
	    // Create a map of plant IDs to plant names
	    const plantMap = new Map();
	    this.plants.forEach(plant => {
	        plantMap.set(plant.id, plant.name);
	    });
	    
	    // If we don't have plants loaded, load them
	    if (plantMap.size === 0) {
	        console.log('Loading plants for task enrichment...');
	        await this.loadPlants();
	        this.plants.forEach(plant => {
	            plantMap.set(plant.id, plant.name);
	        });
	    }
	    
	    // Enrich tasks with plant names
	    return tasks.map(task => {
	        return {
	            ...task,
				plant_name: task.plant_name || plantMap.get(task.plantId) || `Plant #${task.plantId}`
	        };
	    });
	}

    updatePlantsUI() {
        const plantsGrid = document.getElementById('plantsGrid');
        if (!plantsGrid) {
            console.warn('plantsGrid element not found');
            return;
        }
        
        if (this.plants.length === 0) {
            plantsGrid.innerHTML = `
                <div class="no-plants" style="grid-column: 1 / -1; text-align: center; padding: 40px;">
                    <i class="fas fa-seedling" style="font-size: 48px; color: #ddd; margin-bottom: 15px;"></i>
                    <p>No plants added yet</p>
                    <button class="btn btn-primary" onclick="custodianDashboard.showAddPlantModal()">
                        <i class="fas fa-plus"></i> Add Your First Plant
                    </button>
                </div>
            `;
            return;
        }

        // Show latest 4 plants
        const recentPlants = this.plants.slice(0, 4);
        plantsGrid.innerHTML = recentPlants.map(plant => `
            <div class="plant-card" onclick="custodianDashboard.showPlantDetails(${plant.id})">
                <div class="plant-image">
                    ${plant.imageUrl ? 
                        `<img src="${plant.imageUrl}" alt="${plant.name}" onerror="this.style.display='none'; this.parentElement.innerHTML='<i class=\\'fas fa-seedling\\' style=\\'font-size: 24px; color: #27ae60;\\'></i>';">` :
                        `<i class="fas fa-seedling" style="font-size: 24px; color: #27ae60;"></i>`
                    }
                </div>
                <div class="plant-name">${plant.name}</div>
                <div class="plant-date">${this.formatDate(plant.datePlanted)}</div>
            </div>
        `).join('');
        
        console.log('Plants UI updated:', recentPlants.length, 'plants displayed');
    }

	updateTasksUI() {
	    console.log('Updating tasks UI with tasks:', this.tasks);
	    
	    const tasksList = document.getElementById('tasksList');
	    const allTasksList = document.getElementById('allTasksList');
	    
	    if (!this.tasks || this.tasks.length === 0) {
	        console.log('No tasks to display');
	        const noTasksHtml = `
	            <div class="no-tasks" style="text-align: center; padding: 20px; color: #666;">
	                <i class="fas fa-tasks" style="font-size: 32px; margin-bottom: 10px;"></i>
	                <p>No maintenance tasks</p>
	            </div>
	        `;
	        
	        if (tasksList) tasksList.innerHTML = noTasksHtml;
	        if (allTasksList) allTasksList.innerHTML = noTasksHtml;
	        return;
	    }

	    // Show pending tasks in dashboard (limit to 4)
	    const pendingTasks = this.tasks
	        .filter(task => task.status === 'pending')
	        .slice(0, 4);
	    
	    console.log('Pending tasks for dashboard:', pendingTasks.length);
	    
	    // Update dashboard tasks list
	    if (tasksList) {
	        if (pendingTasks.length === 0) {
	            tasksList.innerHTML = `
	                <div class="no-tasks" style="text-align: center; padding: 20px; color: #666;">
	                    <i class="fas fa-check-circle" style="font-size: 32px; margin-bottom: 10px;"></i>
	                    <p>No pending tasks</p>
	                </div>
	            `;
	        } else {
	            tasksList.innerHTML = pendingTasks.map(task => `
	                <div class="task-item">
	                    <div class="task-header">
	                        <div class="task-plant">${task.plant_name || 'Unknown Plant'}</div>
	                        <div class="task-type">${task.taskType || 'Maintenance'}</div>
	                    </div>
	                    <div class="task-description">${task.description || 'No description'}</div>
	                    <div class="task-date">Due: ${this.formatDate(task.scheduledDate)}</div>
	                </div>
	            `).join('');
	        }
	    }

	    // Update all tasks in maintenance modal
	    if (allTasksList) {
	        allTasksList.innerHTML = this.tasks.map(task => `
	            <div class="task-item">
	                <div class="task-header">
	                    <div class="task-plant">${task.plant_name || 'Unknown Plant'}</div>
	                    <div class="status ${task.status?.toLowerCase() || 'pending'}">${task.status || 'pending'}</div>
	                </div>
	                <div class="task-description">
	                    <strong>${task.taskType || 'Task'}:</strong> ${task.description || 'No description provided'}
	                </div>
	                <div class="task-date">
	                    Scheduled: ${this.formatDate(task.scheduledDate)}
	                    ${task.completedDate ? ` • Completed: ${this.formatDate(task.completedDate)}` : ''}
	                </div>
	                <div class="task-actions" style="margin-top: 10px; display: flex; gap: 8px;">
	                    ${(task.status === 'pending' || !task.status) ? 
	                        `<button class="btn btn-primary" onclick="custodianDashboard.updateTaskStatus(${task.id}, 'completed')" style="padding: 5px 10px; font-size: 12px;">
	                            <i class="fas fa-check"></i> Complete
	                        </button>` : ''
	                    }
	                    <button class="btn btn-danger" onclick="custodianDashboard.deleteTask(${task.id})" style="padding: 5px 10px; font-size: 12px;">
	                        <i class="fas fa-trash"></i> Delete
	                    </button>
	                </div>
	            </div>
	        `).join('');
	    }
	    
	    console.log('Tasks UI updated:', this.tasks.length, 'total tasks,', pendingTasks.length, 'pending');
	}

	updateStats() {
	    this.updateElementText('totalPlants', this.plants.length);
	    
	    const pendingTasksCount = this.tasks.filter(task => 
	        task.status === 'pending'
	    ).length;
	    
	    this.updateElementText('pendingTasks', pendingTasksCount);
	    
	    console.log('Stats updated - Plants:', this.plants.length, 'Pending tasks:', pendingTasksCount);
	}

	async handleCreateTask(e) {
	    e.preventDefault();
	    console.log('Handling task creation...');
	    
	    const form = e.target;
	    const formData = new FormData(form);

	    // Validate plant selection
	    const plantId = formData.get('plantId');
	    if (!plantId) {
	        console.error('No plant selected');
	        this.showNotification('Please select a plant', 'error');
	        return;
	    }

	    try {
	        console.log('Submitting task with data:', {
	            plantId: formData.get('plantId'),
	            taskType: formData.get('taskType'),
	            description: formData.get('description'),
	            scheduledDate: formData.get('scheduledDate')
	        });

	        const response = await fetch('custodian/maintenance', {
	            method: 'POST',
	            body: formData, // Use FormData directly instead of URLSearchParams
	            credentials: 'include'
	            // Remove Content-Type header - let browser set it with boundary for FormData
	        });

	        const result = await response.json();
	        console.log('Task creation result:', result);
	                        
	        if (result.success) {
	            console.log('Task created successfully, reloading tasks...');
	            this.showNotification('Maintenance task created successfully!', 'success');
	            form.reset();
	            
	            // Reload tasks and wait for completion
	            await this.loadTasks();
	            
	            // Switch to view tasks tab to show the newly created task
	            this.switchToViewTasksTab();
	            
	            this.hideMaintenanceModal();
	        } else {
	            throw new Error(result.message);
	        }
	    } catch (error) {
	        console.error('Error creating task:', error);
	        this.showNotification('Error creating task: ' + error.message, 'error');
	    }
	}
	
	async handleAddPlant(e) {
	    e.preventDefault(); // CRITICAL: Prevent default form submission and page refresh
	    console.log('Handling plant addition...');
	    
	    const form = e.target;
	    const formData = new FormData(form);

	    // Show loading state
	    const submitBtn = form.querySelector('button[type="submit"]');
	    const originalText = submitBtn.innerHTML;
	    submitBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Adding Plant...';
	    submitBtn.disabled = true;

	    try {
	        console.log('Submitting plant with data:');
	        // Log form data for debugging
	        for (let [key, value] of formData.entries()) {
	            console.log(`${key}:`, value);
	        }

	        const response = await fetch('custodian/plants', {
	            method: 'POST',
	            body: formData, // Use FormData directly for file upload
	            credentials: 'include'
	            // Don't set Content-Type header - let browser set it with boundary for FormData
	        });

	        // Check if response is OK
	        if (!response.ok) {
	            const errorText = await response.text();
	            console.error('Server response not OK:', response.status, errorText);
	            throw new Error(`HTTP error! status: ${response.status}`);
	        }

	        // Check if response is JSON
	        const contentType = response.headers.get('content-type');
	        if (!contentType || !contentType.includes('application/json')) {
	            const text = await response.text();
	            console.error('Non-JSON response:', text);
	            throw new Error('Server returned non-JSON response');
	        }

	        const result = await response.json();
	        console.log('Plant addition result:', result);
	                        
	        if (result.success) {
	            console.log('Plant created successfully, reloading plants...');
	            this.showNotification('Plant added successfully!', 'success');
	            form.reset();
	            this.setCurrentDate(); // Reset date to today
	            
	            // Reload plants and update UI
	            await this.loadPlants();
	            this.hideAddPlantModal();
	        } else {
	            throw new Error(result.message || 'Failed to add plant');
	        }
	    } catch (error) {
	        console.error('Error adding plant:', error);
	        this.showNotification('Error adding plant: ' + error.message, 'error');
	    } finally {
	        // Reset button state
	        submitBtn.innerHTML = originalText;
	        submitBtn.disabled = false;
	    }
	}
	
	// Update the handleCreateTask method
	async handleCreateTask(e) {
	    e.preventDefault();
	    console.log('Handling task creation...');
	    
	    const form = e.target;
	    const formData = new FormData(form);

	    // Validate plant selection
	    const plantId = formData.get('plantId');
	    if (!plantId) {
	        console.error('No plant selected');
	        this.showNotification('Please select a plant', 'error');
	        return;
	    }

	    try {
	        console.log('Submitting task with data:', {
	            plantId: formData.get('plantId'),
	            taskType: formData.get('taskType'),
	            description: formData.get('description'),
	            scheduledDate: formData.get('scheduledDate')
	        });

	        const response = await fetch('custodian/maintenance', {
	            method: 'POST',
	            body: new URLSearchParams(formData),
	            headers: {
	                'Content-Type': 'application/x-www-form-urlencoded',
	            },
	            credentials: 'include'
	        });

	        // Check if response is JSON
	        const contentType = response.headers.get('content-type');
	        if (!contentType || !contentType.includes('application/json')) {
	            const text = await response.text();
	            console.error('Non-JSON response:', text);
	            throw new Error('Server returned non-JSON response');
	        }

	        const result = await response.json();
	        console.log('Task creation result:', result);
	                        
	        if (result.success) {
	            console.log('Task created successfully, reloading tasks...');
	            this.showNotification('Maintenance task created successfully!', 'success');
	            form.reset();
	            
	            // Reload tasks and wait for completion
	            await this.loadTasks();
	            
	            // Switch to view tasks tab to show the newly created task
	            this.switchToViewTasksTab();
	            
	            this.hideMaintenanceModal();
	        } else {
	            throw new Error(result.message);
	        }
	    } catch (error) {
	        console.error('Error creating task:', error);
	        this.showNotification('Error creating task: ' + error.message, 'error');
	    }
	}

	// Add helper method to switch to view tasks tab
	switchToViewTasksTab() {
	    const viewTasksTab = document.querySelector('[data-tab="viewTasks"]');
	    if (viewTasksTab) {
	        this.switchMaintenanceTab({ target: viewTasksTab });
	    }
	}


    showPlantDetails(plantId) {
        console.log('Showing plant details for ID:', plantId);
        const plant = this.plants.find(p => p.id === plantId);
        if (!plant) {
            console.warn('Plant not found with ID:', plantId);
            return;
        }

        this.currentPlantId = plantId;
        this.showPlantDetailsModal(plant);
    }

    // Updated plant details modal with improved map functionality
    showPlantDetailsModal(plant) {
        // Populate fields
        document.getElementById('detailName').textContent = plant.name || '';
        document.getElementById('detailSpecies').textContent = plant.species || '';
        document.getElementById('detailCategory').textContent = plant.category || '';
        document.getElementById('detailDatePlanted').textContent = plant.datePlanted || '';
        document.getElementById('detailSource').textContent = plant.sourceOfSeedling || '';
        document.getElementById('detailDescription').textContent = plant.description || '';
        
        const imgEl = document.getElementById('plantDetailImg');
        if (plant.imageUrl) {
            imgEl.src = plant.imageUrl;
            imgEl.style.display = 'block';
            imgEl.onerror = function() {
                this.style.display = 'none';
            };
        } else {
            imgEl.style.display = 'none';
        }

        // Initialize Leaflet map
        const container = document.getElementById('plantMap');
        const mapContainer = document.getElementById('plantMapContainer');
        
        // Clear any previous map content
        container.innerHTML = '';
        // Set fixed height if CSS doesn't already
        container.style.height = '300px';

        // Create map
        const map = L.map('plantMap', { attributionControl: false });

        // Add tile layer (OpenStreetMap)
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            tileSize: 512,
            zoomOffset: -1
        }).addTo(map);

        // If coordinates exist, add marker and zoom to it
        if (plant.locationLat && plant.locationLng) {
            const lat = parseFloat(plant.locationLat);
            const lng = parseFloat(plant.locationLng);

            const marker = L.marker([lat, lng]).addTo(map);

            // Create popup content with image + name
            const popupHtml = `
                <div style="text-align:center;">
                    ${plant.imageUrl ? `<img src="${plant.imageUrl}" style="max-width:200px;max-height:150px;display:block;margin:auto;" alt="Plant Image"/>` : ''}
                    <div style="margin-top:6px;"><strong>${this.escapeHtml(plant.name || '')}</strong></div>
                    <div>${this.escapeHtml(plant.species || '')}</div>
                </div>`;
            marker.bindPopup(popupHtml);

            map.setView([lat, lng], 15);
            marker.openPopup();
            mapContainer.style.display = 'block';
        } else {
            // No coords: center on world view and hide map container
            map.setView([0, 0], 2);
            mapContainer.style.display = 'none';
        }

        // Store map reference for cleanup
        this.map = map;

        // Show modal
        const detailsModal = document.getElementById('plantDetailsModal');
        if (detailsModal) {
            detailsModal.classList.add('show');
            console.log('Plant details modal shown with map');
        }
    }

    // Small helper escape to avoid XSS if values come from server
    escapeHtml(unsafe) {
        if (!unsafe) return '';
        return unsafe
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/\"/g, "&quot;")
            .replace(/\'/g, "&#039;");
    }
	
	//new update
	showConfirmationModal(title, message, confirmCallback, cancelCallback) {
	    // Create modal HTML if it doesn't exist
	    if (!document.getElementById('confirmationModal')) {
	        const modalHTML = `
	            <div class="modal" id="confirmationModal">
	                <div class="modal-content confirmation-modal">
	                    <div class="modal-header">
	                        <h3 id="confirmationTitle">Confirm Action</h3>
	                    </div>
	                    <div class="modal-body">
	                        <div class="confirmation-icon">
	                            <i class="fas fa-exclamation-triangle"></i>
	                        </div>
	                        <p id="confirmationMessage">Are you sure you want to proceed?</p>
	                    </div>
	                    <div class="modal-footer">
	                        <button class="btn btn-secondary" id="confirmCancelBtn">Cancel</button>
	                        <button class="btn btn-danger" id="confirmActionBtn">Confirm</button>
	                    </div>
	                </div>
	            </div>
	        `;
	        document.body.insertAdjacentHTML('beforeend', modalHTML);
	    }

	    // Set modal content
	    document.getElementById('confirmationTitle').textContent = title;
	    document.getElementById('confirmationMessage').textContent = message;

	    const modal = document.getElementById('confirmationModal');
	    const confirmBtn = document.getElementById('confirmActionBtn');
	    const cancelBtn = document.getElementById('confirmCancelBtn');

	    // Remove existing event listeners
	    const newConfirmBtn = confirmBtn.cloneNode(true);
	    const newCancelBtn = cancelBtn.cloneNode(true);
	    confirmBtn.parentNode.replaceChild(newConfirmBtn, confirmBtn);
	    cancelBtn.parentNode.replaceChild(newCancelBtn, cancelBtn);

	    // Add new event listeners
	    newConfirmBtn.addEventListener('click', () => {
	        this.hideConfirmationModal();
	        if (confirmCallback) confirmCallback();
	    });

	    newCancelBtn.addEventListener('click', () => {
	        this.hideConfirmationModal();
	        if (cancelCallback) cancelCallback();
	    });

	    // Show modal
	    modal.classList.add('show');
	}

	// Add this method to hide the confirmation modal
	hideConfirmationModal() {
	    const modal = document.getElementById('confirmationModal');
	    if (modal) {
	        modal.classList.remove('show');
	    }
	}

	// Update the deletePlant method to use the confirmation modal
	async deletePlant() {
	    if (!this.currentPlantId) {
	        console.warn('No plant selected for deletion');
	        return;
	    }

	    const plant = this.plants.find(p => p.id === this.currentPlantId);
	    const plantName = plant ? plant.name : 'this plant';

	    this.showConfirmationModal(
	        'Delete Plant',
	        `Are you sure you want to delete "${plantName}"? This action cannot be undone.`,
	        async () => {
	            // User confirmed deletion
	            try {
	                const response = await fetch(`custodian/plants?id=${this.currentPlantId}`, {
	                    method: 'DELETE',
	                    credentials: 'include'
	                });

	                const result = await response.json();
	                
	                if (result.success) {
	                    //this.showNotification('Plant deleted successfully!', 'success');
	                    this.hidePlantDetailsModal();
	                    await this.loadPlants();
	                    this.updateTaskPlantDropdown();
	                } else {
	                    throw new Error(result.message);
	                }
	            } catch (error) {
	                console.error('Error deleting plant:', error);
	                //this.showNotification('Error deleting plant: ' + error.message, 'error');
	            }
	        },
	        () => {
	            // User cancelled deletion
	            console.log('Plant deletion cancelled by user');
	        }
	    );
	}

	async deleteTask(taskId) {
	    this.showConfirmationModal(
	        'Delete Task',
	        'Are you sure you want to delete this task?',
	        async () => {
	            try {
	                const response = await fetch(`custodian/maintenance?id=${taskId}`, {
	                    method: 'DELETE',
	                    credentials: 'include'
	                });

	                const result = await response.json();
	                
	                if (result.success) {
	                    //this.showNotification('Task deleted successfully!', 'success');
	                    await this.loadTasks();
	                } else {
	                    throw new Error(result.message);
	                }
	            } catch (error) {
	                console.error('Error deleting task:', error);
	                //this.showNotification('Error deleting task: ' + error.message, 'error');
	            }
	        },
	        () => {
	            console.log('Task deletion cancelled by user');
	        }
	    );
	}

    async updateTaskStatus(taskId, status) {
        try {
            const response = await fetch(`custodian/maintenance?id=${taskId}&status=${status}`, {
                method: 'PUT',
                credentials: 'include'
            });

            const result = await response.json();
            
            if (result.success) {
                //this.showNotification('Task status updated!', 'success');
                await this.loadTasks();
            } else {
                throw new Error(result.message);
            }
        } catch (error) {
            console.error('Error updating task:', error);
            //this.showNotification('Error updating task: ' + error.message, 'error');
        }
    }

    updateTaskPlantDropdown() {
        const dropdown = document.getElementById('taskPlant');
        if (dropdown) {
            dropdown.innerHTML = '<option value="">-- Select Plant --</option>' +
                this.plants.map(plant => 
                    `<option value="${plant.id}">${plant.name}</option>`
                ).join('');
            console.log('Task plant dropdown updated with', this.plants.length, 'plants');
        }
    }

    handleImageCapture(e) {
        const file = e.target.files[0];
        if (!file) return;

        console.log('Image captured:', file.name, file.size, 'bytes');

        // Extract EXIF data for GPS coordinates
        this.extractGPSFromImage(file).then(coords => {
            if (coords) {
                console.log('GPS coordinates extracted:', coords);
            }
        });

        // Preview image before upload
        this.previewImage(file);
    }

    previewImage(file) {
        const reader = new FileReader();
        reader.onload = (e) => {
            console.log('Image preview loaded');
        };
        reader.readAsDataURL(file);
    }

    extractGPSFromImage(file) {
        return new Promise((resolve) => {
            const reader = new FileReader();
            reader.onload = function(e) {
                // use a library like exif-js
                resolve(null);
            };
            reader.readAsArrayBuffer(file);
        });
    }

    triggerProfilePictureUpload() {
        const profilePictureInput = document.getElementById('profilePicture');
        if (profilePictureInput) {
            profilePictureInput.click();
        }
    }

    async handleProfilePictureChange(e) {
        const file = e.target.files[0];
        if (!file) return;

        // Validate file type
        if (!file.type.startsWith('image/')) {
            //this.showNotification('Please select a valid image file', 'error');
            return;
        }

        // Validate file size (max 5MB)
        if (file.size > 5 * 1024 * 1024) {
            //this.showNotification('Image size should be less than 5MB', 'error');
            return;
        }

        try {
            // Show loading state
            const changePictureBtn = document.getElementById('changePictureBtn');
            changePictureBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Uploading...';
            changePictureBtn.disabled = true;

            const formData = new FormData();
            formData.append('profilePicture', file);

            const response = await fetch('custodian/profile-picture', {
                method: 'POST',
                body: formData,
                credentials: 'include'
            });

            const result = await response.json();
            
            if (result.success) {
                // Update profile picture in session storage and UI
                sessionStorage.setItem('profilePicture', result.profilePictureUrl);
                this.updateProfilePictureUI();
                //this.showNotification('Profile picture updated successfully!', 'success');
                
                // Clear the file input
                e.target.value = '';
            } else {
                throw new Error(result.message || 'Failed to upload profile picture');
            }
        } catch (error) {
            console.error('Error uploading profile picture:', error);
            //this.showNotification('Error updating profile picture: ' + error.message, 'error');
        } finally {
            // Reset button state
            const changePictureBtn = document.getElementById('changePictureBtn');
            if (changePictureBtn) {
                changePictureBtn.innerHTML = '<i class="fas fa-camera"></i> Change Photo';
                changePictureBtn.disabled = false;
            }
        }
    }

    // Modal management
    showAddPlantModal() {
        this.hideAllModals();
        const modal = document.getElementById('addPlantModal');
        if (modal) modal.classList.add('show');
    }

    hideAddPlantModal() {
        const modal = document.getElementById('addPlantModal');
        if (modal) modal.classList.remove('show');
    }

    hidePlantDetailsModal() {
        const modal = document.getElementById('plantDetailsModal');
        if (modal) modal.classList.remove('show');
        this.currentPlantId = null;
        if (this.map) {
            this.map.remove();
            this.map = null;
        }
    }

	showMaintenanceModal() {
	    this.hideAllModals();
	    this.updateTaskPlantDropdown();
	    
	    // Show loading state immediately for View Tasks tab
	    const allTasksList = document.getElementById('allTasksList');
	    if (allTasksList) {
	        allTasksList.innerHTML = `
	            <div class="loading-placeholder">
	                <i class="fas fa-spinner fa-spin"></i> Loading tasks...
	            </div>
	        `;
	    }
	    
	    const modal = document.getElementById('maintenanceModal');
	    if (modal) modal.classList.add('show');
	    
	    // Force reload tasks when modal is opened
	    this.loadTasks().then(() => {
	        console.log('Maintenance modal shown with refreshed tasks');
	        
	        // Ensure View Tasks tab shows the updated tasks
	        this.updateTasksUI();
	        
	    }).catch(error => {
	        console.error('Error loading tasks for modal:', error);
	        const modal = document.getElementById('maintenanceModal');
	        if (modal) modal.classList.add('show');
	    });
	}

    hideMaintenanceModal() {
        const modal = document.getElementById('maintenanceModal');
        if (modal) modal.classList.remove('show');
    }

    showProfileModal() {
        this.hideAllModals();
        const modal = document.getElementById('profileModal');
        if (modal) modal.classList.add('show');
    }

    hideProfileModal() {
        const modal = document.getElementById('profileModal');
        if (modal) modal.classList.remove('show');
    }

    hideAllModals() {
        document.querySelectorAll('.modal').forEach(modal => {
            modal.classList.remove('show');
        });
    }

    // Navigation
    showDashboard() {
        window.scrollTo(0, 0);
    }

    showPlants() {
        this.showAllPlants();
    }

    showAllPlants() {
        const plantsSection = document.querySelector('.plants-section');
        if (plantsSection) {
            plantsSection.scrollIntoView({ behavior: 'smooth' });
        }
    }

    showAllTasks() {
        this.showMaintenanceModal();
        const viewTasksTab = document.querySelector('[data-tab="viewTasks"]');
        if (viewTasksTab) {
            this.switchMaintenanceTab({ target: viewTasksTab });
        }
    }

    switchMaintenanceTab(e) {
        const tabName = e.target.getAttribute('data-tab');
        
        // Update tab buttons
        document.querySelectorAll('.maintenance-tabs .tab-btn').forEach(btn => {
            btn.classList.remove('active');
        });
        e.target.classList.add('active');
        
        // Update tab content
        document.querySelectorAll('.tab-content').forEach(content => {
            content.classList.remove('active');
        });
        const targetTab = document.getElementById(tabName + 'Tab');
        if (targetTab) {
            targetTab.classList.add('active');
        }
    }

    // Utility methods
    setCurrentDate() {
        const today = new Date().toISOString().split('T')[0];
        this.updateElementValue('datePlanted', today);
        this.updateElementValue('taskDate', today);
    }

    updateElementValue(elementId, value) {
        const element = document.getElementById(elementId);
        if (element) {
            element.value = value;
        }
    }

	formatDate(dateString) {
	    if (!dateString) return 'No date';
	    
	    try {
	        const date = new Date(dateString);
	        return date.toLocaleDateString('en-US', {
	            year: 'numeric',
	            month: 'short',
	            day: 'numeric'
	        });
	    } catch (error) {
	        console.error('Error formatting date:', dateString, error);
	        return 'Invalid date';
	    }
	}

    showNotification(message, type = 'info') {
        console.log(`Notification: ${message} (${type})`);
        const notification = document.createElement('div');
        notification.className = `notification ${type}`;
        notification.innerHTML = `
            <div class="notification-content">
                <i class="fas fa-${type === 'success' ? 'check' : type === 'error' ? 'exclamation-triangle' : 'info'}"></i>
                <span>${message}</span>
            </div>
        `;

        // Add styles
        notification.style.cssText = `
            position: fixed;
            top: 20px;
            right: 20px;
            background: ${type === 'success' ? '#27ae60' : type === 'error' ? '#e74c3c' : '#3498db'};
            color: white;
            padding: 15px 20px;
            border-radius: 8px;
            box-shadow: 0 4px 15px rgba(0,0,0,0.2);
            z-index: 3000;
            max-width: 300px;
            animation: slideIn 0.3s ease;
        `;

        document.body.appendChild(notification);

        // Remove after 3 seconds
        setTimeout(() => {
            notification.style.animation = 'slideOut 0.3s ease';
            setTimeout(() => {
                if (notification.parentNode) {
                    notification.parentNode.removeChild(notification);
                }
            }, 300);
        }, 3000);
    }

    async logout() {
        try {
            console.log('Logging out...');
            
            // Call server to invalidate session - using GET since your servlet uses doGet
            await fetch('logout', {
                method: 'GET',
                credentials: 'include'
            });
        } catch (error) {
            console.error('Error during logout:', error);
        } finally {
            // Always clear client-side storage and redirect
            sessionStorage.clear();
            localStorage.clear();
            window.location.href = 'LoginPage.html';
        }
    }
}

// Add CSS for notifications
const notificationStyles = `
@keyframes slideIn {
    from { transform: translateX(100%); opacity: 0; }
    to { transform: translateX(0); opacity: 1; }
}

@keyframes slideOut {
    from { transform: translateX(0); opacity: 1; }
    to { transform: translateX(100%); opacity: 0; }
}

.notification {
    font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
}

.notification-content {
    display: flex;
    align-items: center;
    gap: 10px;
}

.notification-content i {
    font-size: 18px;
}
`;

// Add notification styles to document
if (!document.querySelector('#notification-styles')) {
    const styleSheet = document.createElement('style');
    styleSheet.id = 'notification-styles';
    styleSheet.textContent = notificationStyles;
    document.head.appendChild(styleSheet);
}

// Initialize dashboard when DOM is loaded
let custodianDashboard;

document.addEventListener('DOMContentLoaded', function() {
    console.log('DOM Content Loaded - Starting Custodian Dashboard');
    
    // Create dashboard instance - removed testing delay
    console.log('Creating CustodianDashboard instance...');
    custodianDashboard = new CustodianDashboard();
});

// Global function for onclick handlers
window.showAddPlantModal = function() {
    if (custodianDashboard) {
        custodianDashboard.showAddPlantModal();
    } else {
        console.warn('CustodianDashboard not initialized yet');
    }
};

window.showPlantDetails = function(plantId) {
    if (custodianDashboard) {
        custodianDashboard.showPlantDetails(plantId);
    } else {
        console.warn('CustodianDashboard not initialized yet');
    }
};

window.updateTaskStatus = function(taskId, status) {
    if (custodianDashboard) {
        custodianDashboard.updateTaskStatus(taskId, status);
    } else {
        console.warn('CustodianDashboard not initialized yet');
    }
};

window.deleteTask = function(taskId) {
    if (custodianDashboard) {
        custodianDashboard.deleteTask(taskId);
    } else {
        console.warn('CustodianDashboard not initialized yet');
    }
};