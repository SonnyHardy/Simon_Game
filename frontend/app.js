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
    .getElementById("register-form-form")
    .addEventListener("submit", function (event) {
        event.preventDefault();

        const username = document.getElementById("register-username").value;
        const email = document.getElementById("register-email").value;

        const userData = {
            username: username,
            email: email,
        };

        fetch("/api/users", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
            },
            body: JSON.stringify(userData),
        })
            .then((response) => {
                if (!response.ok) throw new Error("User creation failed");
                return response.text();
            })
            .then((data) => {
                alert(data);
                document.getElementById("register-form").reset();
            })
            .catch((error) => {
                console.error("Error:", error);
                alert("Error creating user");
            });
    });


