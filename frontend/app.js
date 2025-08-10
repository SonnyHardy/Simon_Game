document
  .getElementById("btn-open-controller")
  ?.addEventListener("click", function () {
    const body = document.body;
    const gameId = body.dataset.gameId || localStorage.getItem("gameId") || "";
    const userId = body.dataset.userId || localStorage.getItem("userId") || "";
    const username = localStorage.getItem('username') || document.getElementById('username')?.value || '';
    const controllerId = `web-${Math.random().toString(36).slice(2,8)}`;

    const url = `./controller/controller.html?gameId=${encodeURIComponent(gameId)}&userId=${encodeURIComponent(userId)}&id=${encodeURIComponent(controllerId)}&username=${encodeURIComponent(username)}`;
    window.open(url, "Webcontroller", "resizable,height=720,width=520");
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

(() => {
   const API_BASE = ""; // use NGINX proxy: relative /api
  const form = document.getElementById("register-form");
  if (!form) return;

  const modalEl   = document.getElementById("registrationModal");
  const modalInst = () => bootstrap.Modal.getOrCreateInstance(modalEl);
  const triggerEl = document.querySelector('[data-bs-target="#registrationModal"]'); // lien/bouton d’ouverture

  const getVal = (id) => document.getElementById(id).value.trim();

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    const username       = getVal("register-username");
    const email          = getVal("register-email");
    const password       = document.getElementById("register-password").value;
    const repeatPassword = document.getElementById("repeat-password").value;

    // --- validations basiques ---
    if (!username) { alert("Username is required."); return; }
    if (!email)    { alert("Email is required.");    return; }
    // petit test email simple (ne remplace pas une vraie validation back)
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      alert("Please enter a valid email address.");
      return;
    }
    if (password.length < 6) {
      alert("Password must be at least 6 characters.");
      return;
    }
    if (password !== repeatPassword) {
      alert("Passwords don't match!");
      return;
    }

    // payload (ton backend peut ignorer password si la colonne n’existe pas)
    const userData = { username, email, password };

    // désactiver le bouton pour éviter le double clic
    const submitBtn = form.querySelector('button[type="submit"]');
    submitBtn?.setAttribute("disabled", "true");

    try {
      // Utilise une URL relative pour passer par NGINX -> backend
      const res = await fetch(`/api/users`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(userData),
      });

      // certaines implémentations renvoient du JSON, d’autres du texte
      const raw = await res.text();
      let data;
      try { data = raw ? JSON.parse(raw) : {}; } catch { data = { message: raw }; }

      if (!res.ok) {
        const msg = data?.message || raw || `HTTP ${res.status}`;
        throw new Error(msg);
      }

      // succès
      alert("Registration successful!");
      form.reset();

      // switch to lobby view after registration + implicit login flow left to login form
      document.getElementById('login-section')?.setAttribute('style','');
      document.getElementById('lobby-section')?.setAttribute('style','display:none');

      // accessibilité: retire le focus du modal avant de le fermer
      if (document.activeElement && modalEl.contains(document.activeElement)) {
        document.activeElement.blur();
      }
      // quand le modal est fermé, rends le focus au bouton d’ouverture
      modalEl.addEventListener("hidden.bs.modal", () => {
        triggerEl?.focus();
      }, { once: true });

      modalInst().hide();

      // (optionnel) stocker l'id créé si renvoyé par l'API + username
      if (data?.id || data?.userId) {
        localStorage.setItem("userId", data.id || data.userId);
      }
      if (username) localStorage.setItem('username', username);
    } catch (err) {
      console.error(err);
      alert("Registration failed: " + err.message);
    } finally {
      submitBtn?.removeAttribute("disabled");
    }
  });
})();

// Logout button
document.getElementById('btn-logout')?.addEventListener('click', async () => {
  try {
    await fetch('/api/auth/logout', { method:'POST', credentials:'include' });
  } catch {}
  // clear local state
  localStorage.removeItem('userId');
  localStorage.removeItem('gameId');
  // show login
  document.getElementById('login-section')?.setAttribute('style','');
  document.getElementById('lobby-section')?.setAttribute('style','display:none');
});

