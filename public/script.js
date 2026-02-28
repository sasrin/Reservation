const API_BASE_URL = 'http://localhost:5000/api';

let currentUser = null;

document.addEventListener('DOMContentLoaded', function() {
    showSection('loginSection');
    
    document.getElementById('loginForm').addEventListener('submit', handleLogin);
    document.getElementById('reservationForm').addEventListener('submit', handleAddReservation);
    
    setMinDates();
});

function setMinDates() {
    const today = new Date().toISOString().split('T')[0];
    document.getElementById('checkInDate').setAttribute('min', today);
    document.getElementById('checkOutDate').setAttribute('min', today);
    
    document.getElementById('checkInDate').addEventListener('change', function() {
        document.getElementById('checkOutDate').setAttribute('min', this.value);
    });
}

function showSection(sectionId) {
    const sections = document.querySelectorAll('.section');
    sections.forEach(section => section.classList.remove('active'));
    
    const targetSection = document.getElementById(sectionId);
    if (targetSection) {
        targetSection.classList.add('active');
    }
    
    hideAllMessages();
}

function hideAllMessages() {
    const messages = document.querySelectorAll('.error-message, .message, .reservation-details, .bill-details');
    messages.forEach(msg => msg.style.display = 'none');
}

async function handleLogin(event) {
    event.preventDefault();
    
    const username = document.getElementById('username').value;
    const password = document.getElementById('password').value;
    const errorDiv = document.getElementById('loginError');
    
    try {
        const response = await fetch(`${API_BASE_URL}/login`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({ username, password })
        });
        
        const data = await response.json();
        
        if (response.ok) {
            currentUser = data.user;
            showSection('mainMenuSection');
            document.getElementById('loginForm').reset();
        } else {
            errorDiv.textContent = data.message || 'Login failed. Please try again.';
            errorDiv.style.display = 'block';
        }
    } catch (error) {
        errorDiv.textContent = 'Network error. Please check your connection.';
        errorDiv.style.display = 'block';
    }
}

function logout() {
    currentUser = null;
    showSection('loginSection');
    document.getElementById('username').value = '';
    document.getElementById('password').value = '';
}

async function handleAddReservation(event) {
    event.preventDefault();
    
    const reservation = {
        reservationNumber: document.getElementById('reservationNumber').value,
        guestName: document.getElementById('guestName').value,
        address: document.getElementById('address').value,
        contactNumber: document.getElementById('contactNumber').value,
        roomType: document.getElementById('roomType').value,
        checkInDate: document.getElementById('checkInDate').value,
        checkOutDate: document.getElementById('checkOutDate').value
    };
    
    const messageDiv = document.getElementById('reservationMessage');
    
    try {
        const response = await fetch(`${API_BASE_URL}/reservations`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify(reservation)
        });
        
        const data = await response.json();
        
        if (response.ok) {
            messageDiv.textContent = data.message || 'Reservation added successfully!';
            messageDiv.className = 'message success';
            messageDiv.style.display = 'block';
            document.getElementById('reservationForm').reset();
            
            setTimeout(() => {
                showSection('mainMenuSection');
            }, 2000);
        } else {
            messageDiv.textContent = data.message || 'Failed to add reservation.';
            messageDiv.className = 'message error';
            messageDiv.style.display = 'block';
        }
    } catch (error) {
        messageDiv.textContent = 'Network error. Please try again.';
        messageDiv.className = 'message error';
        messageDiv.style.display = 'block';
    }
}

async function searchReservation() {
    const reservationNumber = document.getElementById('searchReservationNumber').value;
    const detailsDiv = document.getElementById('reservationDetails');
    
    if (!reservationNumber) {
        detailsDiv.innerHTML = '<p style="color: #e53e3e;">Please enter a reservation number.</p>';
        detailsDiv.style.display = 'block';
        return;
    }
    
    try {
        const response = await fetch(`${API_BASE_URL}/reservations/${reservationNumber}`);
        const data = await response.json();
        
        if (response.ok) {
            displayReservationDetails(data);
        } else {
            detailsDiv.innerHTML = `<p style="color: #e53e3e;">${data.message || 'Reservation not found.'}</p>`;
            detailsDiv.style.display = 'block';
        }
    } catch (error) {
        detailsDiv.innerHTML = '<p style="color: #e53e3e;">Network error. Please try again.</p>';
        detailsDiv.style.display = 'block';
    }
}

function displayReservationDetails(reservation) {
    const detailsDiv = document.getElementById('reservationDetails');
    
    const checkInDate = new Date(reservation.checkInDate).toLocaleDateString();
    const checkOutDate = new Date(reservation.checkOutDate).toLocaleDateString();
    
    detailsDiv.innerHTML = `
        <h3>Reservation Details</h3>
        <div class="detail-row">
            <span><strong>Reservation Number:</strong></span>
            <span>${reservation.reservationNumber}</span>
        </div>
        <div class="detail-row">
            <span><strong>Guest Name:</strong></span>
            <span>${reservation.guestName}</span>
        </div>
        <div class="detail-row">
            <span><strong>Address:</strong></span>
            <span>${reservation.address}</span>
        </div>
        <div class="detail-row">
            <span><strong>Contact Number:</strong></span>
            <span>${reservation.contactNumber}</span>
        </div>
        <div class="detail-row">
            <span><strong>Room Type:</strong></span>
            <span>${reservation.roomType}</span>
        </div>
        <div class="detail-row">
            <span><strong>Check-in Date:</strong></span>
            <span>${checkInDate}</span>
        </div>
        <div class="detail-row">
            <span><strong>Check-out Date:</strong></span>
            <span>${checkOutDate}</span>
        </div>
    `;
    
    detailsDiv.style.display = 'block';
}

async function calculateBill() {
    const reservationNumber = document.getElementById('billReservationNumber').value;
    const billDiv = document.getElementById('billDetails');
    
    if (!reservationNumber) {
        billDiv.innerHTML = '<p style="color: #e53e3e;">Please enter a reservation number.</p>';
        billDiv.style.display = 'block';
        return;
    }
    
    try {
        const response = await fetch(`${API_BASE_URL}/reservations/${reservationNumber}/bill`);
        const data = await response.json();
        
        if (response.ok) {
            displayBillDetails(data);
        } else {
            billDiv.innerHTML = `<p style="color: #e53e3e;">${data.message || 'Reservation not found.'}</p>`;
            billDiv.style.display = 'block';
        }
    } catch (error) {
        billDiv.innerHTML = '<p style="color: #e53e3e;">Network error. Please try again.</p>';
        billDiv.style.display = 'block';
    }
}

function displayBillDetails(billData) {
    const billDiv = document.getElementById('billDetails');
    
    const checkInDate = new Date(billData.checkInDate).toLocaleDateString();
    const checkOutDate = new Date(billData.checkOutDate).toLocaleDateString();
    
    billDiv.innerHTML = `
        <h3>Bill Details</h3>
        <div class="detail-row">
            <span><strong>Reservation Number:</strong></span>
            <span>${billData.reservationNumber}</span>
        </div>
        <div class="detail-row">
            <span><strong>Guest Name:</strong></span>
            <span>${billData.guestName}</span>
        </div>
        <div class="detail-row">
            <span><strong>Room Type:</strong></span>
            <span>${billData.roomType}</span>
        </div>
        <div class="detail-row">
            <span><strong>Check-in Date:</strong></span>
            <span>${checkInDate}</span>
        </div>
        <div class="detail-row">
            <span><strong>Check-out Date:</strong></span>
            <span>${checkOutDate}</span>
        </div>
        <div class="detail-row">
            <span><strong>Number of Nights:</strong></span>
            <span>${billData.numberOfNights}</span>
        </div>
        <div class="detail-row">
            <span><strong>Room Rate per Night:</strong></span>
            <span>$${billData.roomRate.toFixed(2)}</span>
        </div>
        <div class="detail-row">
            <span><strong>Total Amount:</strong></span>
            <span>$${billData.totalAmount.toFixed(2)}</span>
        </div>
    `;
    
    billDiv.style.display = 'block';
}

function generateReservationNumber() {
    const date = new Date();
    const dateStr = date.toISOString().split('T')[0].replace(/-/g, '');
    const random = Math.floor(Math.random() * 1000).toString().padStart(3, '0');
    return `RES-${dateStr}-${random}`;
}

