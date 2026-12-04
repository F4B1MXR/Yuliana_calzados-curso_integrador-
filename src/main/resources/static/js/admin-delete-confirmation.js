const deleteModalElement = document.getElementById('deleteConfirmationModal');
const deleteModal = new bootstrap.Modal(deleteModalElement);
const deleteMessage = deleteModalElement.querySelector('[data-delete-message]');
const confirmDeleteButton = deleteModalElement.querySelector('[data-confirm-delete]');
let formToDelete = null;
let confirmedForm = null;

document.addEventListener('submit', (event) => {
    const form = event.target.closest('form[data-confirm-delete]');
    if (!form) {
        return;
    }

    if (form === confirmedForm) {
        confirmedForm = null;
        return;
    }

    event.preventDefault();
    formToDelete = form;
    const entity = form.dataset.confirmEntity;
    const name = form.dataset.confirmName;
    deleteMessage.textContent = name
        ? `¿Deseas eliminar ${entity} «${name}»? Esta acción no se puede deshacer.`
        : `¿Deseas eliminar ${entity}? Esta acción no se puede deshacer.`;
    deleteModal.show();
});

confirmDeleteButton.addEventListener('click', () => {
    if (!formToDelete) {
        return;
    }

    confirmedForm = formToDelete;
    formToDelete.requestSubmit();
    formToDelete = null;
    deleteModal.hide();
});

deleteModalElement.addEventListener('hidden.bs.modal', () => {
    formToDelete = null;
});
