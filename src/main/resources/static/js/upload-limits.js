(function () {
    'use strict';
    const MAX = 3 * 1024 * 1024;
    const MESSAGE = 'Chaque fichier doit faire 3 Mo maximum.';
    function validate(input) {
        if (!(input instanceof HTMLInputElement) || input.type !== 'file') return true;
        const oversized = Array.from(input.files || []).find(file => file.size > MAX);
        let feedback = input.parentElement && input.parentElement.querySelector(':scope > .upload-size-feedback');
        if (!feedback) {
            feedback = document.createElement('small');
            feedback.className = 'upload-size-feedback';
            feedback.setAttribute('role', 'alert');
            feedback.style.cssText = 'display:block;color:#b42318;margin-top:6px;';
            input.insertAdjacentElement('afterend', feedback);
        }
        if (oversized) {
            input.value = '';
            input.setCustomValidity(MESSAGE);
            feedback.textContent = MESSAGE + ' Fichier refusé : ' + oversized.name;
            return false;
        }
        input.setCustomValidity('');
        feedback.textContent = '';
        return true;
    }
    document.addEventListener('change', e => {
        if (e.target.matches('input[type="file"]')) validate(e.target);
    }, true);
    document.addEventListener('submit', e => {
        const form = e.target;
        if (!(form instanceof HTMLFormElement)) return;
        const invalid = Array.from(form.querySelectorAll('input[type="file"]')).filter(input => !validate(input));
        if (invalid.length) {
            e.preventDefault();
            invalid[0].reportValidity();
            invalid[0].focus();
        }
    }, true);
})();