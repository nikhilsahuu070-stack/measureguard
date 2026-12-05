function toggleMobileMenu() {
    const nav = document.getElementById("navLinks");
    if (nav) {
        nav.classList.toggle("open");
    }
}

function togglePasswordVisibility(inputId, iconId) {
    const input = document.getElementById(inputId);
    const icon = document.getElementById(iconId);
    if (!input) return;

    if (input.type === "password") {
        input.type = "text";
        if (icon) {
            icon.classList.remove("fa-eye");
            icon.classList.add("fa-eye-slash");
        }
    } else {
        input.type = "password";
        if (icon) {
            icon.classList.remove("fa-eye-slash");
            icon.classList.add("fa-eye");
        }
    }
}

function validateLoginForm() {
    const email = document.getElementById("loginEmail").value.trim();
    const password = document.getElementById("loginPassword").value;
    const errorBox = document.getElementById("clientLoginError");

    if (!email || !email.includes("@")) {
        errorBox.textContent = "Please enter a valid email address.";
        errorBox.style.display = "block";
        return false;
    }
    if (!password || password.length < 4) {
        errorBox.textContent = "Please enter your password.";
        errorBox.style.display = "block";
        return false;
    }
    errorBox.style.display = "none";
    return true;
}

function filterTable(inputId, tableId) {
    const query = document.getElementById(inputId).value.toLowerCase();
    const rows = document.querySelectorAll("#" + tableId + " tbody tr");
    rows.forEach(row => {
        row.style.display = row.textContent.toLowerCase().includes(query) ? "" : "none";
    });
}

function previewImage(input, imgElementId) {
    const img = document.getElementById(imgElementId);
    if (!img || !input.files || !input.files[0]) return;
    const reader = new FileReader();
    reader.onload = e => {
        img.src = e.target.result;
        img.style.display = "block";
    };
    reader.readAsDataURL(input.files[0]);
}

function fillGpsFields(latId, lonId, statusId) {
    const status = document.getElementById(statusId);
    if (!navigator.geolocation) {
        if (status) status.textContent = "GPS not supported by this browser.";
        return;
    }
    if (status) status.textContent = "Capturing GPS...";
    navigator.geolocation.getCurrentPosition(
        pos => {
            document.getElementById(latId).value = pos.coords.latitude.toFixed(6);
            document.getElementById(lonId).value = pos.coords.longitude.toFixed(6);
            if (status) status.textContent = "GPS captured!";
        },
        err => {
            if (status) status.textContent = "GPS skipped (" + err.message + ")";
        },
        { timeout: 6000 }
    );
}