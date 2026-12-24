(function () {
    "use strict";
    const panel = document.getElementById("ficheGenerationPanel");
    if (!panel) return;

    const title = document.getElementById("ficheGenerationTitle");
    const message = document.getElementById("ficheGenerationMessage");
    const retryButton = document.getElementById("ficheGenerationRetry");
    const downloadButton = document.getElementById("telechargerFicheBtn");
    const submitButton = document.getElementById("genererFicheBtn");
    const form = document.getElementById("ficheForm");
    const stateUrl = panel.dataset.stateUrl;
    const streamBase = panel.dataset.streamBase;
    let eventSource = null;
    let currentFicheId = null;

    const labels = {
        EN_ATTENTE: ["Votre demande est enregistrée", "Votre fiche est en attente de traitement. Vous pourrez la télécharger dès qu'elle sera prête."],
        EN_COURS: ["Génération de votre fiche en cours", "Le document est en cours de création et d'envoi. Vous pouvez rester sur cette page ou revenir plus tard."],
        TERMINEE: ["Votre fiche est prête", "La génération est terminée. Vous pouvez maintenant télécharger votre fiche PDF."],
        ECHEC: ["La génération n'a pas abouti", "Une erreur est survenue pendant la création du PDF. Vous pouvez relancer la génération."]
    };

    function render(status) {
        const state = labels[status];
        if (!state) return;
        panel.hidden = false;
        title.textContent = state[0];
        title.dataset.status = status;
        message.textContent = state[1];
        panel.classList.toggle("is-error", status === "ECHEC");
        panel.classList.toggle("is-success", status === "TERMINEE");
        retryButton.hidden = status !== "ECHEC";

        if (downloadButton) {
            const ready = status === "TERMINEE";
            downloadButton.classList.toggle("disabled", !ready);
            downloadButton.setAttribute("aria-disabled", String(!ready));
            if (ready) downloadButton.removeAttribute("tabindex");
            else downloadButton.setAttribute("tabindex", "-1");
        }
        if (submitButton) submitButton.disabled = true;
    }

    function closeStream() {
        if (eventSource) {
            eventSource.close();
            eventSource = null;
        }
    }

    function connectToEvents(ficheId) {
        closeStream();
        eventSource = new EventSource(streamBase + ficheId + "/evenements");
        eventSource.addEventListener("generation", function (event) {
            render(event.data);
            if (event.data === "TERMINEE" || event.data === "ECHEC") closeStream();
        });
        // On ferme après une rupture : pas de boucle de reconnexion si la session
        // a expiré ou si le proxy a fermé le flux. Un rechargement relit l'état une fois.
        eventSource.onerror = function () {
            closeStream();
            message.textContent = "Le suivi a été interrompu. Actualisez la page pour récupérer le dernier état.";
        };
    }

    async function loadCurrentState() {
        try {
            const response = await fetch(stateUrl, {
                credentials: "same-origin",
                headers: { "Accept": "application/json" }
            });
            if (!response.ok) return;
            const data = await response.json();
            currentFicheId = data.ficheId;
            render(data.statut);
            if (data.statut === "EN_ATTENTE" || data.statut === "EN_COURS") {
                connectToEvents(currentFicheId);
            }
        } catch (error) {
            console.warn("Impossible de récupérer l'état de la fiche.", error);
        }
    }

    if (form) {
        form.addEventListener("submit", function () {
            if (submitButton) {
                submitButton.disabled = true;
                submitButton.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Enregistrement…';
            }
        });
    }

    retryButton.addEventListener("click", async function () {
        if (!currentFicheId) return;
        retryButton.disabled = true;
        retryButton.textContent = "Relance en cours…";
        const csrf = document.querySelector('input[name="_csrf"]');
        const headers = { "Accept": "application/json" };
        if (csrf) headers["X-CSRF-TOKEN"] = csrf.value;

        try {
            const response = await fetch(streamBase + currentFicheId + "/relancer", {
                method: "POST",
                credentials: "same-origin",
                headers
            });
            if (!response.ok) {
                const error = await response.json().catch(() => ({}));
                message.textContent = error.message || "La relance est momentanément impossible.";
                retryButton.disabled = false;
                retryButton.innerHTML = '<i class="fas fa-redo"></i> Relancer la génération';
                return;
            }
            render("EN_ATTENTE");
            retryButton.disabled = false;
            retryButton.innerHTML = '<i class="fas fa-redo"></i> Relancer la génération';
            connectToEvents(currentFicheId);
        } catch (error) {
            message.textContent = "Connexion interrompue. Actualisez la page pour vérifier l'état de votre fiche.";
            retryButton.disabled = false;
            retryButton.innerHTML = '<i class="fas fa-redo"></i> Relancer la génération';
        }
    });

    loadCurrentState();
})();
