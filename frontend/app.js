document
    .getElementById("open-webcontroller")
    .addEventListener("click", function () {
        window.open(
            "./controller/controller.html",
            "Webcontroller",
            "resizable,height=600,width=550"
        );
    });

document
    .getElementById("create-form")
    .addEventListener("submit", function (event) {
        event.preventDefault();
        const message = document.getElementById("create-message").value;

        fetch("/api/objects", {
            method: "POST",
            headers: {
                "Content-Type": "text/plain",
            },
            body: message,
        })
            .then((response) => response.text())
            .then((data) => alert(data))
            .catch((error) => console.error("Error:", error));
    });

document
    .getElementById("update-form")
    .addEventListener("submit", function (event) {
        event.preventDefault();
        const id = document.getElementById("update-id").value;
        const message = document.getElementById("update-message").value;

        fetch(`/api/objects/${id}`, {
            method: "PUT",
            headers: {
                "Content-Type": "text/plain",
            },
            body: message,
        })
            .then((response) => response.text())
            .then((data) => alert(data))
            .catch((error) => console.error("Error:", error));
    });

document
    .getElementById("delete-form")
    .addEventListener("submit", function (event) {
        event.preventDefault();
        const id = document.getElementById("delete-id").value;

        fetch(`/api/objects/${id}`, {
            method: "DELETE",
        })
            .then((response) => response.text())
            .then((data) => alert(data))
            .catch((error) => console.error("Error:", error));
    });

document
    .getElementById("fetch-objects")
    .addEventListener("click", function () {
        fetch("/api/objects")
            .then((response) => response.json())
            .then((data) => {
                const objectsList = document.getElementById("objects-list");
                objectsList.innerHTML = "";
                data.forEach((object) => {
                    const listItem = document.createElement("li");
                    listItem.className = "list-group-item";
                    listItem.textContent = `ID: ${object.id}, Message: ${object.message}, Created At: ${object.created_at}`;
                    objectsList.appendChild(listItem);
                });
            })
            .catch((error) => console.error("Error:", error));
    });

document
    .getElementById("register-form")
    .addEventListener("submit", function (event) {
        event.preventDefault();

        const username = document.getElementById("register-username").value;
        const email = document.getElementById("register-email").value;
        const password = document.getElementById("register-password").value;
        const userData = {
            username: username,
            email: email,
            password: password,
        };

        fetch("http://localhost:8080/api/users", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
            },
            body: JSON.stringify(userData),
        })
            .then(async (response) => {
                const text = await response.text();
                if (!response.ok) {
                    throw new Error(`Server error ${response.status}: ${text}`);
                }
                alert(text);
                document.getElementById("register-form").reset();
            })
            .catch((error) => {
                console.error("Error:", error);
                alert("Error creating user: " + error.message);
            });

    });


document.getElementById('openControllerModal').addEventListener('click', function () {
    fetch('controller/controller.html')
        .then(response => {
            if (!response.ok) throw new Error('Fehler beim Laden von HTML');
            return response.text();
        })
        .then(html => {
            // Supprimer tous les <script> dans le HTML
            const cleanedHtml = html
                .replace(/href="controller\.css"/g, 'href="controller/controller.css"')
                .replace(/src="controller\.js"/g, '') // au cas où
                .replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '') // supprimer scripts
                .replace(/type="module"/g, '');

            // Injecter le HTML nettoyé dans le modal
            document.getElementById('controllerModalBody').innerHTML = cleanedHtml;

            // Ajouter le CSS si nécessaire
            if (!document.getElementById('controller-style')) {
                const controllerStyle = document.createElement('link');
                controllerStyle.rel = 'stylesheet';
                controllerStyle.href = 'controller/controller.css';
                controllerStyle.id = 'controller-style';
                document.head.appendChild(controllerStyle);
            }

            // Retirer un ancien script si présent
            const existingScript = document.getElementById('controller-script');
            if (existingScript) existingScript.remove();

            // Ajouter le nouveau script JS
            const script = document.createElement('script');
            script.src = 'controller/controller.js';
            script.id = 'controller-script';
            // script.type = 'module'; // ajoute-le si nécessaire

            script.onload = () => {
                if (typeof initController === 'function') {
                    initController();
                } else {
                    console.warn('initController() non défini');
                }
            };

            document.body.appendChild(script);
        })
        .catch(err => console.error('Error :', err));
});



/**
 * Holt Spielerdaten vom Backend und zeigt sie in der Lobby-Tabelle an
 */
async function fetchAndDisplayPlayers() {
    try {
        // 1. Spielerdaten vom Backend abrufen
        const response = await fetch('http://localhost:8080/api/users');
        const users = await response.json();

        // 2. Tabellenkörper auswählen
        const tableBody = document.getElementById('lobby-table-body');
        tableBody.innerHTML = ''; // Tabelle leeren

        // 3. Tabelle mit Daten füllen
        users.forEach((user, index) => {
            const row = document.createElement('tr');

            row.innerHTML = `
                <td>${index + 1}</td>
                <td>${user.username || 'Spieler Unbekannt'}</td>
                <td>${user.id || 'Webcontroller'}</td>
                <td>${getRandomStatus()}</td> <!-- Zufälliger Status für Demo-Zwecke -->
                <td>0</td> <!-- Standard-Runde -->
                <td>${generateRandomTime()}</td> <!-- Zufällige Zeit für Demo-Zwecke -->
            `;

            tableBody.appendChild(row);
        });

    } catch (error) {
        console.error('Fehler beim Laden der Spielerdaten:', error);
        // Fehlermeldung in der Tabelle anzeigen
        document.getElementById('lobby-table-body').innerHTML = `
            <tr>
                <td colspan="6" class="text-danger">Fehler beim Laden der Daten</td>
            </tr>
        `;
    }
}

/**
 * Generiert einen zufälligen Spielstatus
 * @returns {string} 'ready' oder 'not ready'
 */
function getRandomStatus() {
    const statuses = ['ready', 'not ready'];
    return statuses[Math.floor(Math.random() * statuses.length)];
}

/**
 * Generiert eine zufällige Spielzeit für Demo-Zwecke
 * @returns {string} Formatierte Zeit (z.B. "0min 03s 452ms")
 */
function generateRandomTime() {
    const ms = Math.floor(Math.random() * 5000);
    const minutes = Math.floor(ms / 60000);
    const seconds = Math.floor((ms % 60000) / 1000);
    const milliseconds = ms % 1000;
    return `${minutes}min ${seconds.toString().padStart(2, '0')}s ${milliseconds.toString().padStart(3, '0')}ms`;
}

// Funktion beim Laden der Seite aufrufen
document.addEventListener('DOMContentLoaded', fetchAndDisplayPlayers);