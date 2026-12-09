// ==========================================
// WELCOME MESSAGE
// ==========================================

function showMessage() {
    alert("Welcome to PeerLearn!");
}


// ==========================================
// STUDENT REGISTRATION
// ==========================================

document.getElementById("registerForm")?.addEventListener("submit", async function(event) {

    event.preventDefault();

    const password = document.getElementById("password").value;
    const confirmPassword = document.getElementById("confirmPassword").value;
    const email = document.getElementById("email").value;
    const message = document.getElementById("message");

    if (password !== confirmPassword) {
        message.innerText = "Passwords do not match!";
        return;
    }

    try {

        message.innerText = "Creating your account...";

        const response = await fetch("http://localhost:8080/api/register", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded"
            },
            body: new URLSearchParams(new FormData(this)).toString()
        });

        const result = await response.text();

        if (!response.ok) {
            message.innerText = result;
            return;
        }

        localStorage.setItem("studentEmail", email);

        message.innerText = "Registration successful!";

        window.location.href = "dashboard.html";

    } catch (error) {

        console.error(error);
        message.innerText = "Cannot connect to Java server!";

    }

});


// ==========================================
// STUDENT LOGIN
// ==========================================

document.getElementById("loginForm")?.addEventListener("submit", async function(event) {

    event.preventDefault();

    const email = document.getElementById("loginEmail").value;
    const password = document.getElementById("loginPassword").value;
    const message = document.getElementById("loginMessage");

    try {

        message.innerText = "Checking login details...";

        const response = await fetch("http://localhost:8080/api/login", {
            method: "POST",
            headers: {
                "Content-Type": "application/x-www-form-urlencoded"
            },
            body: new URLSearchParams({
                email: email,
                password: password
            }).toString()
        });

        const result = await response.text();

        if (!response.ok) {
            message.innerText = result;
            return;
        }

        localStorage.setItem("studentEmail", email);

        message.innerText = "Login successful!";

        window.location.href = "dashboard.html";

    } catch (error) {

        console.error(error);
        message.innerText = "Cannot connect to Java server!";

    }

});


// ==========================================
// DASHBOARD
// ==========================================

function showDashboardMessage(section) {

    const message = document.getElementById("dashboardMessage");

    if (message) {
        message.innerText = "You selected: " + section;
    }

}


// ==========================================
// SKILLS
// ==========================================

document.getElementById("skillsForm")?.addEventListener("submit", function(event) {

    event.preventDefault();

    const teach = document.getElementById("teachSkill").value;
    const learn = document.getElementById("learnSkill").value;

    document.getElementById("skillsMessage").innerText =
        "Skills saved! You can teach: " + teach +
        " | You want to learn: " + learn;

});


// ==========================================
// SEARCH STUDENTS
// ==========================================

function searchStudents() {

    const skill = document.getElementById("searchSkill").value.trim();

    const students = [
        { name: "Rahul", skill: "Python" },
        { name: "Ananya", skill: "Java" },
        { name: "Kiran", skill: "HTML" },
        { name: "Priya", skill: "Python" }
    ];

    const results = students.filter(student =>
        student.skill.toLowerCase().includes(skill.toLowerCase())
    );

    let output = "";

    if (skill === "" || results.length === 0) {

        output = "No students found. Enter a valid skill.";

    } else {

        results.forEach(student => {

            output += `
                <div class="dashboard-card" style="margin: 20px auto;">
                    <h2>${student.name}</h2>
                    <p>Can teach: ${student.skill}</p>
                    <button onclick="alert('Learning request sent!')">
                        Send Request
                    </button>
                </div>
            `;

        });

    }

    document.getElementById("studentResults").innerHTML = output;

}


// ==========================================
// FEEDBACK
// ==========================================

document.getElementById("feedbackForm")?.addEventListener("submit", function(event) {

    event.preventDefault();

    const name = document.getElementById("studentName").value;
    const rating = document.getElementById("rating").value;
    const feedback = document.getElementById("feedbackText").value;

    document.getElementById("feedbackMessage").innerText =
        "Thank you! Feedback submitted for " + name +
        ". Rating: " + rating + "/5";

    this.reset();

});


// ==========================================
// LOAD STUDENT PROFILE FROM MYSQL
// ==========================================

document.addEventListener("DOMContentLoaded", async function() {

    if (!document.getElementById("profileName")) {
        return;
    }

    const email = localStorage.getItem("studentEmail");

    if (!email) {

        document.getElementById("profileName").innerText =
            "Please register or log in first.";

        return;

    }

    try {

        const response = await fetch(
            "http://localhost:8080/api/profile?email=" +
            encodeURIComponent(email)
        );

        if (!response.ok) {
            throw new Error("Profile not found");
        }

        const student = await response.json();

        document.getElementById("profileName").innerText =
            student.name;

        document.getElementById("profileStudentId").innerText =
            student.studentId;

        document.getElementById("profileEmail").innerText =
            student.email;

        document.getElementById("profileTeach").innerText =
            student.teachSkills || "Not added";

        document.getElementById("profileLearn").innerText =
            student.learnSkills || "Not added";

    } catch (error) {

        console.error(error);

        document.getElementById("profileName").innerText =
            "Unable to load profile.";

    }

});
// ==========================================
// LOAD LEARNING REQUESTS
// ==========================================

async function loadLearningRequests() {

    const email = localStorage.getItem("studentEmail");

    if (!email) {
        document.getElementById("receivedRequests").innerText =
            "Please login first.";
        return;
    }

    try {

        // LOAD RECEIVED REQUESTS

        const receivedResponse = await fetch(
            "http://localhost:8080/api/requests?email=" +
            encodeURIComponent(email) + "&type=received"
        );

        const received = await receivedResponse.json();

        const receivedDiv = document.getElementById("receivedRequests");

        receivedDiv.innerHTML = "";

        if (received.length === 0) {
            receivedDiv.innerText = "No requests received yet.";
        }

        received.forEach(request => {

            const card = document.createElement("div");
            card.className = "dashboard-card";

            const title = document.createElement("h3");
            title.textContent = "From: " + request.sender;

            const skill = document.createElement("p");
            skill.textContent = "Skill: " + request.skill;

            const status = document.createElement("p");
            status.textContent = "Status: " + request.status;

            card.append(title, skill, status);

            if (request.status === "PENDING") {

                const acceptButton = document.createElement("button");
                acceptButton.textContent = "Accept";

                acceptButton.onclick = () =>
                    updateRequest(request.id, "ACCEPTED");

                const rejectButton = document.createElement("button");
                rejectButton.textContent = "Reject";

                rejectButton.onclick = () =>
                    updateRequest(request.id, "REJECTED");

                card.append(acceptButton, rejectButton);
            }

            receivedDiv.appendChild(card);

        });


        // LOAD SENT REQUESTS

        const sentResponse = await fetch(
            "http://localhost:8080/api/requests?email=" +
            encodeURIComponent(email) + "&type=sent"
        );

        const sent = await sentResponse.json();

        const sentDiv = document.getElementById("sentRequests");

        sentDiv.innerHTML = "";

        if (sent.length === 0) {
            sentDiv.innerText = "You haven't sent any requests.";
        }

        sent.forEach(request => {

            const card = document.createElement("div");
            card.className = "dashboard-card";

            const title = document.createElement("h3");
            title.textContent = "To: " + request.receiver;

            const skill = document.createElement("p");
            skill.textContent = "Skill: " + request.skill;

            const status = document.createElement("p");
            status.textContent = "Status: " + request.status;

            card.append(title, skill, status);

            sentDiv.appendChild(card);

        });

    } catch (error) {

        console.error(error);

        document.getElementById("receivedRequests").innerText =
            "Unable to load requests. Check Java server.";

    }

}


// ==========================================
// ACCEPT OR REJECT REQUEST
// ==========================================

async function updateRequest(id, status) {

    const email = localStorage.getItem("studentEmail");

    try {

        const response = await fetch(
            "http://localhost:8080/api/request/update",
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/x-www-form-urlencoded"
                },
                body: new URLSearchParams({
                    id: id,
                    email: email,
                    status: status
                }).toString()
            }
        );

        const result = await response.text();

        alert(result);

        if (response.ok) {
            loadLearningRequests();
        }

    } catch (error) {

        console.error(error);
        alert("Unable to update request.");

    }

}


// ==========================================
// START REQUESTS PAGE
// ==========================================

document.addEventListener("DOMContentLoaded", function() {

    if (document.getElementById("receivedRequests")) {
        loadLearningRequests();
    }

});