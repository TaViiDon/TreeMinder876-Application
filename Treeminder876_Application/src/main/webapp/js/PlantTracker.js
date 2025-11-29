let map;
let markers = [];
let treesData = [];
let currentTree = null;

// Initialize the plant tracker
document.addEventListener('DOMContentLoaded', function() {
    initPlantTracker();
    //initMap();
	//waitForGoogleMaps();
    loadTreesData();
});

function initPlantTracker() {
    // Logout functionality
    const logoutLink = document.getElementById('logoutLink');
    if (logoutLink) {
        logoutLink.addEventListener('click', function(e) {
            e.preventDefault();
            if (confirm('Are you sure you want to logout?')) {
                window.location.href = 'logout';
            }
        });
    }

    // Search functionality
    const searchInput = document.getElementById('searchTrees');
    searchInput.addEventListener('input', filterTrees);

    // Modal close functionality
    const closeModal = document.getElementById('closeTreeModal');
    const modal = document.getElementById('treeDetailsModal');
    
    if (closeModal) {
        closeModal.addEventListener('click', function() {
            modal.style.display = 'none';
        });
    }

    window.addEventListener('click', function(event) {
        if (event.target === modal) {
            modal.style.display = 'none';
        }
    });
}

// Initialize Google Map
async function initMap() {
    try {
		console.log("Initializing map...");
        // Request needed libraries
        const { Map } = await google.maps.importLibrary("maps");

        // Create map centered on Jamaica
        map = new Map(document.getElementById("map"), {
            zoom: 8,
            center: { lat: 18.1096, lng: -77.2975 }, // Jamaica coordinates
            mapId: "PLANT_TRACKER_MAP"
        });
    } catch (error) {
        console.error('Error initializing map:', error);
    }
}

// Load trees data from server
async function loadTreesData() {
    try {
        console.log('Loading trees data...');
        const response = await fetch('custodian/plants?action=all', {
            credentials: 'include' // Important for session cookies
        });
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        const data = await response.json();
        console.log('Raw response data:', data);
        
        if (Array.isArray(data)) {
            treesData = data;
            console.log(`Successfully loaded ${treesData.length} trees`);
            
            // Debug: Check coordinates
            treesData.forEach((tree, index) => {
                console.log(`Tree ${index}: ID=${tree.id}, Lat=${tree.locationLat}, Lng=${tree.locationLng}`);
            });
            
            updateStatistics();
            await displayTreesList();
            await populateFilters();
            updateMapMarkers();
        } else {
            throw new Error('Invalid data format received');
        }
        
    } catch (error) {
        console.error('Error loading trees data:', error);
        document.getElementById('treesList').innerHTML = 
            '<div class="loading" style="color: #f44336;">Error loading trees data: ' + error.message + '</div>';
    }
}

// Update statistics
function updateStatistics() {
    const totalTrees = treesData.length;
    const totalCustodians = new Set(treesData.map(tree => tree.user_id)).size;
    
    document.getElementById('totalTrees').textContent = totalTrees;
    document.getElementById('totalCustodians').textContent = totalCustodians;
}

// Display trees in the left panel
async function displayTreesList() {
    const treesList = document.getElementById('treesList');
    treesList.innerHTML = '';

    if (treesData.length === 0) {
        treesList.innerHTML = '<div class="loading">No trees found</div>';
        return;
    }

    try {
        // Fetch custodian names for all trees
        const custodianPromises = treesData.map(tree => fetchCustodianDetails(tree.user_id));
        const custodianDetails = await Promise.all(custodianPromises);

        treesData.forEach((tree, index) => {
            const treeItem = document.createElement('div');
            treeItem.className = 'tree-item';
            treeItem.setAttribute('data-tree-id', tree.id);
            
            const custodianName = custodianDetails[index]?.name || `Custodian #${tree.user_id}`;
            
            // Handle tree image
            const treeImageHtml = tree.image_url && tree.image_url !== 'null' && tree.image_url !== '' ?
                `<img src="${tree.image_url}" alt="${tree.name}" class="tree-image" onerror="this.style.display='none'; this.parentElement.innerHTML='<i class=\\'fas fa-tree\\' style=\\'font-size: 24px; color: #27ae60;\\'></i>';">` :
                `<i class="fas fa-tree" style="font-size: 24px; color: #27ae60;"></i>`;
            
            treeItem.innerHTML = `
                <div class="tree-image-container">
                    ${treeImageHtml}
                </div>
                <div class="tree-info">
                    <div class="tree-name">${tree.name || 'Unnamed Tree'}</div>
                    <div class="tree-species">${tree.species || 'Unknown Species'}</div>
                    <div class="tree-custodian">
                        <i class="fas fa-user"></i>
                        ${custodianName}
                    </div>
                </div>
            `;

            treeItem.addEventListener('click', () => {
                selectTree(tree, index);
            });

            treesList.appendChild(treeItem);
        });
    } catch (error) {
        console.error('Error displaying trees list:', error);
        treesList.innerHTML = '<div class="loading" style="color: #f44336;">Error loading tree information</div>';
    }
}

// Populate filter dropdowns
async function populateFilters() {
    const custodianFilter = document.getElementById('custodianFilter');
    const speciesFilter = document.getElementById('speciesFilter');
    
    // Get unique custodians and species
    const custodians = [...new Set(treesData.map(tree => tree.user_id))];
    const species = [...new Set(treesData.map(tree => tree.species).filter(Boolean))];
    
    try {
        // Fetch custodian names for the filter
        const custodianPromises = custodians.map(id => fetchCustodianDetails(id));
        const custodianDetails = await Promise.all(custodianPromises);
        
        // Populate custodian filter with actual names
        custodians.forEach((custodianId, index) => {
            const option = document.createElement('option');
            option.value = custodianId;
            const custodianName = custodianDetails[index]?.name || `Custodian #${custodianId}`;
            option.textContent = custodianName;
            custodianFilter.appendChild(option);
        });
    } catch (error) {
        console.error('Error populating custodian filter:', error);
        // Fallback: just use custodian IDs
        custodians.forEach(custodianId => {
            const option = document.createElement('option');
            option.value = custodianId;
            option.textContent = `Custodian #${custodianId}`;
            custodianFilter.appendChild(option);
        });
    }
    
    // Populate species filter
    species.forEach(speciesName => {
        const option = document.createElement('option');
        option.value = speciesName;
        option.textContent = speciesName;
        speciesFilter.appendChild(option);
    });
    
    // Add filter event listeners
    custodianFilter.addEventListener('change', filterTrees);
    speciesFilter.addEventListener('change', filterTrees);
}

// Filter trees based on search and filters
function filterTrees() {
    const searchTerm = document.getElementById('searchTrees').value.toLowerCase();
    const custodianFilter = document.getElementById('custodianFilter').value;
    const speciesFilter = document.getElementById('speciesFilter').value;
    
    const filteredTrees = treesData.filter(tree => {
        const matchesSearch = !searchTerm || 
            (tree.name && tree.name.toLowerCase().includes(searchTerm)) ||
            (tree.species && tree.species.toLowerCase().includes(searchTerm));
        
        const matchesCustodian = !custodianFilter || tree.user_id == custodianFilter;
        const matchesSpecies = !speciesFilter || tree.species === speciesFilter;
        
        return matchesSearch && matchesCustodian && matchesSpecies;
    });
    
    // Update display with filtered trees
    updateTreesDisplay(filteredTrees);
}

// Update trees display with filtered list
async function updateTreesDisplay(filteredTrees) {
    const treesList = document.getElementById('treesList');
    treesList.innerHTML = '';
    
    if (filteredTrees.length === 0) {
        treesList.innerHTML = '<div class="loading">No trees match your filters</div>';
        return;
    }
    
    try {
        // Fetch custodian names for filtered trees
        const custodianPromises = filteredTrees.map(tree => fetchCustodianDetails(tree.user_id));
        const custodianDetails = await Promise.all(custodianPromises);
        
        filteredTrees.forEach((tree, index) => {
            const treeItem = document.createElement('div');
            treeItem.className = 'tree-item';
            if (currentTree && currentTree.id === tree.id) {
                treeItem.classList.add('active');
            }
            
            // FIXED: Use actual custodian name from fetched details
            const custodianName = custodianDetails[index]?.name || `Custodian #${tree.user_id}`;
            
            // Handle tree image similar to custodian dashboard
            const treeImageHtml = tree.image_url && tree.image_url !== 'null' && tree.image_url !== '' ?
                `<img src="${tree.image_url}" alt="${tree.name}" class="tree-image" onerror="this.style.display='none'; this.parentElement.innerHTML='<i class=\\'fas fa-tree\\' style=\\'font-size: 24px; color: #27ae60;\\'></i>';">` :
                `<i class="fas fa-tree" style="font-size: 24px; color: #27ae60;"></i>`;
            
            treeItem.innerHTML = `
                <div class="tree-image-container">
                    ${treeImageHtml}
                </div>
                <div class="tree-info">
                    <div class="tree-name">${tree.name || 'Unnamed Tree'}</div>
                    <div class="tree-species">${tree.species || 'Unknown Species'}</div>
                    <div class="tree-custodian">
                        <i class="fas fa-user"></i>
                        ${custodianName}
                    </div>
                </div>
            `;

            treeItem.addEventListener('click', () => {
                selectTree(tree, treesData.findIndex(t => t.id === tree.id));
            });

            treesList.appendChild(treeItem);
        });
    } catch (error) {
        console.error('Error updating trees display:', error);
        treesList.innerHTML = '<div class="loading" style="color: #f44336;">Error loading filtered trees</div>';
    }
}

// Select a tree and update map
function selectTree(tree, index) {
    currentTree = tree;
    
    // Update active state in list
    document.querySelectorAll('.tree-item').forEach(item => {
        item.classList.remove('active');
    });
    document.querySelector(`[data-tree-id="${tree.id}"]`).classList.add('active');
    
    // Center map on tree location
    if (tree.locationLat && tree.locationLng) {
        map.setCenter({
            lat: parseFloat(tree.locationLat),
            lng: parseFloat(tree.locationLng)
        });
        map.setZoom(15);
    }
    
    // Show tree details modal
    showTreeDetails(tree);
}

// Show tree details in modal
async function showTreeDetails(tree) {
    try {
        // Fetch custodian details for this specific tree
        const custodianDetails = await fetchCustodianDetails(tree.user_id);
        
        // Update modal content with proper image handling
        const treeImage = document.getElementById('modalTreeImage');
        if (treeImage) {
            if (tree.image_url && tree.image_url !== 'null' && tree.image_url !== '') {
                treeImage.src = tree.image_url;
                treeImage.style.display = 'block';
                treeImage.onerror = function() {
                    this.style.display = 'none';
                };
            } else {
                treeImage.style.display = 'none';
            }
        }
        
        document.getElementById('modalTreeName').textContent = tree.name || 'Unnamed Tree';
        document.getElementById('modalTreeSpecies').textContent = tree.species || 'Unknown Species';
        document.getElementById('modalTreeCategory').textContent = tree.category || 'Not specified';
        
        // Use actual custodian name from the fetched details
        const custodianName = custodianDetails.name || `Custodian #${tree.user_id}`;
        document.getElementById('modalTreeCustodian').textContent = custodianName;
        
        document.getElementById('modalTreeLocation').textContent = 
            tree.locationLat && tree.locationLng ? 
            `Lat: ${tree.locationLat}, Lng: ${tree.locationLng}` : 'Location not available';
        document.getElementById('modalTreeDescription').textContent = tree.description || 'No description provided';
        
        // Update custodian info with actual data
        const custodianImage = document.getElementById('modalCustodianImage');
        if (custodianImage) {
            if (custodianDetails.profile_picture && custodianDetails.profile_picture !== 'null' && custodianDetails.profile_picture !== '') {
                custodianImage.src = custodianDetails.profile_picture;
                custodianImage.style.display = 'block';
                custodianImage.onerror = function() {
                    this.style.display = 'none';
                };
            } else {
                custodianImage.style.display = 'none';
            }
        }
        
        // Use actual custodian name and contact info
        document.getElementById('modalCustodianName').textContent = custodianName;
        
        // UPDATED: Show email, phone, and contact info separately
        const email = custodianDetails.email || 'No email provided';
        const mobile = custodianDetails.mobile || 'No phone provided';
        const contactInfo = custodianDetails.contact || 'Contact information not available';
        
        // Create formatted contact information
        let contactHtml = '';
        if (email && email !== 'No email provided') {
            contactHtml += `<div><i class="fas fa-envelope"></i> ${email}</div>`;
        }
        if (mobile && mobile !== 'No phone provided') {
            contactHtml += `<div><i class="fas fa-phone"></i> ${mobile}</div>`;
        }
        if (contactHtml === '') {
            contactHtml = '<div>Contact information not available</div>';
        }
        
        document.getElementById('modalCustodianContact').innerHTML = contactHtml;
        
        // Show modal
        document.getElementById('treeDetailsModal').style.display = 'flex';
    } catch (error) {
        console.error('Error showing tree details:', error);
        // Fallback: show basic tree info without custodian details
        document.getElementById('modalTreeName').textContent = tree.name || 'Unnamed Tree';
        document.getElementById('modalTreeSpecies').textContent = tree.species || 'Unknown Species';
        document.getElementById('modalTreeCustodian').textContent = `Custodian #${tree.user_id}`;
        document.getElementById('modalCustodianName').textContent = `Custodian #${tree.user_id}`;
        document.getElementById('modalCustodianContact').innerHTML = '<div>Contact information not available</div>';
        document.getElementById('treeDetailsModal').style.display = 'flex';
    }
}

// SIMPLIFIED: Fetch custodian details - removed problematic API call
async function fetchCustodianDetails(userId) {
    try {
        console.log(`Fetching custodian details for user ID: ${userId}`);
        const response = await fetch(`custodian/dashboard?action=getCustodianDetails&userId=${userId}`, {
            credentials: 'include' // Important for session
        });
        
        if (response.ok) {
            const custodianData = await response.json();
            console.log('Custodian details fetched successfully:', custodianData);
            return custodianData;
        } else {
            console.warn(`Failed to fetch custodian details: ${response.status}`);
            // Return default data instead of throwing error
            return {
                name: `Custodian #${userId}`,
                profile_picture: '',
                contact: 'Contact information not available'
            };
        }
    } catch (error) {
        console.error('Error fetching custodian details:', error);
        // Return default data
        return {
            name: `Custodian #${userId}`,
            profile_picture: '',
            contact: 'Contact information not available'
        };
    }
}


// Update map markers with dynamic clustering based on zoom level - FIXED VERSION
function updateMapMarkers() {
    // Clear existing markers
    markers.forEach(marker => marker.setMap(null));
    markers = [];
    
    // Clear any existing clusterer
    if (window.markerCluster) {
        window.markerCluster.setMap(null);
        window.markerCluster = null;
    }

    const { AdvancedMarkerElement } = google.maps.marker;

    // Filter trees with valid coordinates
    const treesWithValidCoords = treesData.filter(tree => {
        const hasCoords = tree.locationLat != null && tree.locationLng != null;
        const lat = parseFloat(tree.locationLat);
        const lng = parseFloat(tree.locationLng);
        return hasCoords && !isNaN(lat) && !isNaN(lng) && lat !== 0 && lng !== 0;
    });

    console.log(`Creating markers for ${treesWithValidCoords.length} trees with valid coordinates`);

    // Create a map to track positions and counts
    const positionCounts = new Map();
    
    // Create markers for each tree with slight offsets for same locations
    treesWithValidCoords.forEach(tree => {
        try {
            let baseLat = parseFloat(tree.locationLat);
            let baseLng = parseFloat(tree.locationLng);
            
            // Create a unique key for this position
            const positionKey = `${baseLat.toFixed(6)},${baseLng.toFixed(6)}`;
            
            // Count how many trees are at this exact position
            const count = positionCounts.get(positionKey) || 0;
            positionCounts.set(positionKey, count + 1);
            
            // Add a small random offset for trees at the same location (except the first one)
            let finalLat = baseLat;
            let finalLng = baseLng;
            
            if (count > 0) {
                // Add a small random offset (approximately 10-50 meters)
                const offset = 0.0001 + (Math.random() * 0.0004); // 0.0001 to 0.0005 degrees
                const angle = Math.random() * 2 * Math.PI; // Random direction
                
                finalLat = baseLat + (offset * Math.cos(angle));
                finalLng = baseLng + (offset * Math.sin(angle));
                
                console.log(`Adding offset to tree ${tree.id} at ${positionKey}: ${offset.toFixed(6)} degrees`);
            }
            
            const marker = new AdvancedMarkerElement({
                position: {
                    lat: finalLat,
                    lng: finalLng
                },
                map: map, // Add directly to map
                title: tree.name || 'Tree'
            });

            marker.addListener('click', () => {
                selectTree(tree, treesData.findIndex(t => t.id === tree.id));
            });

            // Store tree data in marker for reference
            marker.treeData = tree;
            
            markers.push(marker);
        } catch (error) {
            console.error('Error creating marker for tree:', tree.id, error);
        }
    });

    // Log position statistics
    positionCounts.forEach((count, position) => {
        if (count > 1) {
            console.log(`Position ${position} has ${count} trees`);
        }
    });

    // Only add clustering if MarkerClusterer is available
    if (typeof MarkerClusterer !== 'undefined' && markers.length > 0) {
        try {
            window.markerCluster = new MarkerClusterer({
                map: map,
                markers: markers,
                algorithmOptions: {
                    maxZoom: 18, // Increased max zoom to show individual markers sooner
                    gridSize: 60 // Smaller grid size for better separation
                }
            });
            console.log(`Created ${markers.length} markers with clustering (${positionCounts.size} unique positions)`);
        } catch (error) {
            console.error('Error creating MarkerClusterer:', error);
            console.log(`Created ${markers.length} markers without clustering`);
        }
    } else {
        console.log(`Created ${markers.length} markers without clustering (library not available)`);
    }
}

function waitForGoogleMaps() {
  if (window.google && google.maps) {
	console.log("Maps loaded \n",window.google);
    initMap();
  } else {
	console.log("Maps unloaded: ",window.google);
    setTimeout(waitForGoogleMaps, 100); // check again in 100ms
  }
}
