document.querySelectorAll('form[data-custom-validation]').forEach((form) => {
    const fields = Array.from(form.querySelectorAll('input, select, textarea'))
        .filter((field) => field.willValidate);

    const getMessage = (field) => {
        const validity = field.validity;
        const label = field.labels && field.labels.length
            ? field.labels[0].textContent.replace('*', '').trim().toLowerCase()
            : 'este campo';

        if (validity.valueMissing) {
            return field.dataset.validationRequired || `Completa ${label}.`;
        }
        if (validity.typeMismatch && field.type === 'email') {
            return 'Ingresa un correo electrónico válido.';
        }
        if (validity.tooShort) {
            return field.dataset.validationTooShort
                || `Ingresa al menos ${field.minLength} caracteres.`;
        }
        if (validity.tooLong) {
            return `No ingreses más de ${field.maxLength} caracteres.`;
        }
        if (validity.rangeUnderflow) {
            return `El valor debe ser igual o mayor que ${field.min}.`;
        }
        if (validity.rangeOverflow) {
            return `El valor debe ser igual o menor que ${field.max}.`;
        }
        if (validity.stepMismatch) {
            return 'Ingresa un valor válido.';
        }
        if (validity.badInput) {
            return 'Ingresa un valor válido.';
        }
        return 'Revisa la información ingresada.';
    };

    const clearMessage = (field) => {
        field.classList.remove('is-invalid');
        field.removeAttribute('aria-invalid');
        const feedback = Array.from(form.querySelectorAll('[data-validation-for]'))
            .find((message) => message.dataset.validationFor === field.id);
        if (feedback) {
            if (field.getAttribute('aria-describedby') === feedback.id) {
                field.removeAttribute('aria-describedby');
            }
            feedback.remove();
        }
    };

    fields.forEach((field) => {
        field.addEventListener('input', () => clearMessage(field));
        field.addEventListener('change', () => clearMessage(field));
    });

    form.addEventListener('submit', (event) => {
        fields.forEach(clearMessage);

        const invalidFields = fields.filter((field) =>
            !field.closest('.d-none') && !field.validity.valid
        );
        if (invalidFields.length === 0) {
            return;
        }

        event.preventDefault();
        invalidFields.forEach((field) => {
            field.classList.add('is-invalid');
            field.setAttribute('aria-invalid', 'true');

            const feedback = document.createElement('div');
            feedback.className = 'invalid-feedback d-block';
            feedback.dataset.validationFor = field.id;
            feedback.id = `${field.id}-validation-error`;
            feedback.setAttribute('role', 'alert');
            feedback.textContent = getMessage(field);
            field.setAttribute('aria-describedby', feedback.id);

            const container = field.closest('.input-group') || field;
            container.insertAdjacentElement('afterend', feedback);
        });
        invalidFields[0].focus();
    });
});
