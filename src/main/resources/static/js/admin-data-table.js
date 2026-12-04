const normalizeTableText = (value) => String(value)
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLocaleLowerCase('es')
    .trim();

document.querySelectorAll('table[data-client-side-table]').forEach((table) => {
    const controls = document.getElementById(table.dataset.controlsId);
    const footer = document.getElementById(table.dataset.footerId);
    const rows = Array.from(table.querySelectorAll('tbody tr[data-table-row]'));

    if (!controls || !footer) {
        return;
    }

    const search = controls.querySelector('[data-table-search]');
    const filters = Array.from(controls.querySelectorAll('[data-table-filter]'));
    const pageSize = controls.querySelector('[data-table-page-size]');
    const clearButton = controls.querySelector('[data-table-clear]');
    const summary = footer.querySelector('[data-table-summary]');
    const pagination = footer.querySelector('[data-table-pagination]');
    const paginationList = pagination.querySelector('.pagination');
    let currentPage = 1;
    let noResultsRow = null;

    if (rows.length > 0) {
        noResultsRow = document.createElement('tr');
        noResultsRow.hidden = true;
        const messageCell = document.createElement('td');
        messageCell.colSpan = table.tHead.rows[0].cells.length;
        messageCell.className = 'text-center py-4 text-secondary';
        messageCell.textContent = 'No se encontraron registros con esos filtros.';
        noResultsRow.appendChild(messageCell);
        table.tBodies[0].appendChild(noResultsRow);
    }

    filters.forEach((filter) => {
        const key = `filter${filter.dataset.tableFilter[0].toUpperCase()}`
            + filter.dataset.tableFilter.slice(1);
        const values = [...new Set(rows
            .map((row) => row.dataset[key])
            .filter(Boolean))]
            .sort((first, second) => first.localeCompare(second, 'es'));

        values.forEach((value) => {
            const option = document.createElement('option');
            option.value = value;
            option.textContent = value;
            filter.appendChild(option);
        });
    });

    const makePageButton = (label, page, options) => {
        const item = document.createElement('li');
        item.className = `page-item${options.disabled ? ' disabled' : ''}`
            + `${options.active ? ' active' : ''}`;

        if (options.ellipsis) {
            const span = document.createElement('span');
            span.className = 'page-link';
            span.textContent = '…';
            item.appendChild(span);
            return item;
        }

        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'page-link';
        button.textContent = label;
        button.disabled = options.disabled;
        if (options.active) {
            button.setAttribute('aria-current', 'page');
            button.setAttribute('aria-label', `Página ${page}, actual`);
        } else if (label === 'Anterior' || label === 'Siguiente') {
            button.setAttribute('aria-label', label);
        } else {
            button.setAttribute('aria-label', `Ir a la página ${page}`);
        }
        button.addEventListener('click', () => {
            currentPage = page;
            render();
        });
        item.appendChild(button);
        return item;
    };

    const renderPagination = (pageCount) => {
        paginationList.replaceChildren();
        pagination.hidden = pageCount <= 1;
        if (pageCount <= 1) {
            return;
        }

        paginationList.appendChild(makePageButton('Anterior', currentPage - 1, {
            disabled: currentPage === 1
        }));

        let visiblePages = [];
        if (pageCount <= 7) {
            visiblePages = Array.from({ length: pageCount }, (_, index) => index + 1);
        } else {
            visiblePages = [...new Set([
                1,
                currentPage - 1,
                currentPage,
                currentPage + 1,
                pageCount
            ].filter((page) => page >= 1 && page <= pageCount))];
        }

        visiblePages.forEach((page, index) => {
            if (index > 0 && page - visiblePages[index - 1] > 1) {
                paginationList.appendChild(makePageButton('', null, { ellipsis: true }));
            }
            paginationList.appendChild(makePageButton(String(page), page, {
                active: page === currentPage
            }));
        });

        paginationList.appendChild(makePageButton('Siguiente', currentPage + 1, {
            disabled: currentPage === pageCount
        }));
    };

    const render = () => {
        const searchText = normalizeTableText(search.value);
        const selectedFilters = filters.map((filter) => ({
            key: `filter${filter.dataset.tableFilter[0].toUpperCase()}`
                + filter.dataset.tableFilter.slice(1),
            value: filter.value
        }));
        const filteredRows = rows.filter((row) => {
            const rowText = normalizeTableText(row.dataset.search || row.textContent);
            return rowText.includes(searchText)
                && selectedFilters.every(({ key, value }) =>
                    !value || row.dataset[key] === value
                );
        });

        const pageCount = pageSize.value === '-1'
            ? 1
            : Math.max(1, Math.ceil(filteredRows.length / Number(pageSize.value)));
        currentPage = Math.min(currentPage, pageCount);
        const firstIndex = pageSize.value === '-1'
            ? 0
            : (currentPage - 1) * Number(pageSize.value);
        const currentRows = pageSize.value === '-1'
            ? filteredRows
            : filteredRows.slice(firstIndex, firstIndex + Number(pageSize.value));
        const visibleRows = new Set(currentRows);

        rows.forEach((row) => {
            row.hidden = !visibleRows.has(row);
        });

        if (noResultsRow) {
            noResultsRow.hidden = filteredRows.length !== 0;
        }

        const firstResult = filteredRows.length === 0 ? 0 : firstIndex + 1;
        const lastResult = pageSize.value === '-1'
            ? filteredRows.length
            : Math.min(firstIndex + Number(pageSize.value), filteredRows.length);
        summary.textContent = filteredRows.length === 0
            ? 'No hay resultados para los filtros seleccionados.'
            : `Mostrando ${firstResult}–${lastResult} de ${filteredRows.length} registros`;
        renderPagination(pageCount);
    };

    search.addEventListener('input', () => {
        currentPage = 1;
        render();
    });
    filters.forEach((filter) => filter.addEventListener('change', () => {
        currentPage = 1;
        render();
    }));
    pageSize.addEventListener('change', () => {
        currentPage = 1;
        render();
    });
    clearButton.addEventListener('click', () => {
        search.value = '';
        filters.forEach((filter) => {
            filter.value = '';
        });
        currentPage = 1;
        render();
        search.focus();
    });

    render();
});
