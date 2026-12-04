const API_BASE = '/api/v1/inventory';

document.addEventListener('DOMContentLoaded', () => {
    loadInventory();
});

// --- CARGA Y FILTRADO DE INVENTARIO ---

async function loadInventory(url = API_BASE, title = 'Inventario Completo') {
    document.getElementById('viewTitle').textContent = title;
    try {
        const response = await fetch(url);
        if (!response.ok) throw new Error('Error al cargar el inventario');
        const items = await response.json();
        renderInventoryTable(items);
    } catch (error) {
        showToast(error.message, 'error');
    }
}

function renderInventoryTable(items) {
    const tbody = document.getElementById('inventoryTableBody');
    document.getElementById('itemCount').textContent = `${items.length} palet${items.length === 1 ? '' : 's'} / línea${items.length === 1 ? '' : 's'}`;

    if (items.length === 0) {
        tbody.innerHTML = `<tr><td colspan="8" class="empty-state">No hay artículos que coincidan con el filtro seleccionado.</td></tr>`;
        return;
    }

    // Contamos cuántos lotes disponibles hay por SKU para marcar prioridad FEFO
    const availableCountBySku = {};
    items.forEach(i => {
        if (i.status === 'AVAILABLE') {
            availableCountBySku[i.sku] = (availableCountBySku[i.sku] || 0) + 1;
        }
    });

    const firstAvailableSeen = new Set();

    tbody.innerHTML = items.map(item => {
        let priorityBadge = '';
        if (item.status === 'AVAILABLE' && availableCountBySku[item.sku] > 1 && !firstAvailableSeen.has(item.sku)) {
            firstAvailableSeen.add(item.sku);
            priorityBadge = `<span class="badge-fefo">⚡ PRIORIDAD SALIDA</span>`;
        }

        return `
        <tr class="${priorityBadge ? 'row-priority' : ''}">
            <td><span class="sku-code">${escapeHtml(item.sku)}</span></td>
            <td>
                <strong>${escapeHtml(item.name)}</strong>
                ${priorityBadge}
            </td>
            <td>${formatSubcategory(item.subcategory)}</td>
            <td><strong>${escapeHtml(item.location || 'SIN-UBICAR')}</strong></td>
            <td>
                <div><strong>Lote: ${escapeHtml(item.batchNumber || 'SIN-LOTE')}</strong></div>
                <small style="color: #64748b;">${item.expirationDate ? 'Cad: ' + item.expirationDate : ''}</small>
            </td>
            <td><span class="stock-value">${item.quantity}</span> <small>${item.unitOfMeasure}</small></td>
            <td><span class="status-badge status-${item.status}">${item.status === 'AVAILABLE' ? 'DISPONIBLE' : 'AGOTADO'}</span></td>
            <td class="actions-cell">
                <button class="btn btn-sm btn-in" onclick="openMovementModal(${item.id}, '${escapeHtml(item.sku)}', '${escapeHtml(item.batchNumber)}', ${item.quantity}, '${item.unitOfMeasure}', 'INBOUND')">+ Entrada</button>
                <button class="btn btn-sm btn-out" onclick="openMovementModal(${item.id}, '${escapeHtml(item.sku)}', '${escapeHtml(item.batchNumber)}', ${item.quantity}, '${item.unitOfMeasure}', 'OUTBOUND')">- Salida</button>
                <button class="btn btn-sm btn-kardex" onclick="openItemKardexModal(${item.id}, '${escapeHtml(item.sku)}', '${escapeHtml(item.batchNumber)}')">📋 Kardex</button>
            </td>
        </tr>
    `;
    }).join('');
}

let searchTimeout;
function handleSearch() {
    clearTimeout(searchTimeout);
    searchTimeout = setTimeout(() => {
        const query = document.getElementById('searchInput').value.trim();
        setActiveChip(null);
        if (!query) {
            loadInventory(API_BASE, 'Inventario Completo');
        } else {
            loadInventory(`${API_BASE}/search?query=${encodeURIComponent(query)}`, `Resultados para "${query}"`);
        }
    }, 250);
}

function filterAll(btn) {
    document.getElementById('searchInput').value = '';
    setActiveChip(btn);
    loadInventory(API_BASE, 'Inventario Completo');
}

function filterByCategory(category, btn) {
    document.getElementById('searchInput').value = '';
    setActiveChip(btn);
    loadInventory(`${API_BASE}/category/${category}`, `Categoría: ${btn.textContent}`);
}

function filterByFamily(subcategory, btn) {
    document.getElementById('searchInput').value = '';
    setActiveChip(btn);
    loadInventory(`${API_BASE}/family/${subcategory}`, `Familia: ${btn.textContent}`);
}

function clearFilters() {
    const allBtn = document.querySelector('.chip[data-filter-type="ALL"]');
    filterAll(allBtn);
}

function setActiveChip(activeBtn) {
    document.querySelectorAll('.chip').forEach(c => c.classList.remove('active'));
    if (activeBtn) activeBtn.classList.add('active');
}

// --- MOVIMIENTOS (KARDEX) ---

function openMovementModal(itemId, sku, batch, currentQty, uom, defaultType) {
    document.getElementById('movSku').value = itemId;
    document.getElementById('movItemInfo').textContent = `${sku} | Lote: ${batch} (Stock actual: ${currentQty} ${uom})`;
    document.getElementById('movType').value = defaultType;
    document.getElementById('movQuantity').value = '';
    document.getElementById('movReason').value = '';
    document.getElementById('movementModal').classList.remove('hidden');
    document.getElementById('movQuantity').focus();
}

async function submitMovement(event) {
    event.preventDefault();
    const itemId = document.getElementById('movSku').value;
    const payload = {
        type: document.getElementById('movType').value,
        quantity: parseFloat(document.getElementById('movQuantity').value),
        reason: document.getElementById('movReason').value.trim() || null
    };

    try {
        const response = await fetch(`${API_BASE}/${itemId}/movements`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        const data = await response.json();
        if (!response.ok) {
            throw new Error(data.message || 'Error al registrar el movimiento');
        }

        closeModal('movementModal');
        showToast(`Movimiento registrado en lote ${data.batchNumber || ''}: stock actual ${data.newStock} ${data.unitOfMeasure}`, 'success');
        loadInventory();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

// --- ALTA DE ARTÍCULO ---

function openNewItemModal() {
    document.getElementById('newItemForm').reset();
    document.getElementById('newItemModal').classList.remove('hidden');
    document.getElementById('itemSku').focus();
}

async function submitNewItem(event) {
    event.preventDefault();
    const expDate = document.getElementById('itemExpiration').value;
    const payload = {
        sku: document.getElementById('itemSku').value.trim(),
        name: document.getElementById('itemName').value.trim(),
        category: document.getElementById('itemCategory').value,
        subcategory: document.getElementById('itemSubcategory').value,
        quantity: parseFloat(document.getElementById('itemQuantity').value),
        unitOfMeasure: document.getElementById('itemUom').value,
        location: document.getElementById('itemLocation').value.trim() || null,
        batchNumber: document.getElementById('itemBatch').value.trim() || null,
        expirationDate: expDate ? expDate : null
    };

    try {
        const response = await fetch(API_BASE, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        const data = await response.json();
        if (!response.ok) {
            const msg = data.validationErrors
                ? Object.values(data.validationErrors).join(' | ')
                : (data.message || 'Error al crear el artículo');
            throw new Error(msg);
        }

        closeModal('newItemModal');
        showToast(`Artículo ${data.sku} (Lote: ${data.batchNumber}) creado correctamente`, 'success');
        loadInventory();
    } catch (error) {
        showToast(error.message, 'error');
    }
}

// --- VISOR DE KARDEX ---

async function openItemKardexModal(itemId, sku, batch) {
    document.getElementById('kardexModalTitle').textContent = `Historial Kardex — ${sku} (Lote: ${batch})`;
    await loadKardexData(`${API_BASE}/${itemId}/movements`);
    document.getElementById('kardexModal').classList.remove('hidden');
}

async function openGlobalKardexModal() {
    document.getElementById('kardexModalTitle').textContent = 'Últimos 50 Movimientos Globales';
    await loadKardexData(`${API_BASE}/movements/recent`);
    document.getElementById('kardexModal').classList.remove('hidden');
}

async function loadKardexData(url) {
    const tbody = document.getElementById('kardexTableBody');
    tbody.innerHTML = `<tr><td colspan="6" class="empty-state">Cargando historial...</td></tr>`;
    try {
        const response = await fetch(url);
        if (!response.ok) throw new Error('No se pudo cargar el historial');
        const movements = await response.json();

        if (movements.length === 0) {
            tbody.innerHTML = `<tr><td colspan="6" class="empty-state">No hay movimientos registrados.</td></tr>`;
            return;
        }

        tbody.innerHTML = movements.map(m => `
            <tr>
                <td><small>${formatDateTime(m.createdAt)}</small></td>
                <td>
                    <span class="sku-code">${escapeHtml(m.sku)}</span>
                    <div><small style="color: #64748b;">Lote: ${escapeHtml(m.batchNumber || '-')}</small></div>
                </td>
                <td><strong>${formatMovementType(m.type)}</strong></td>
                <td>${m.quantity} ${m.unitOfMeasure}</td>
                <td>${m.previousStock} &rarr; <strong>${m.newStock}</strong></td>
                <td>${escapeHtml(m.reason || '-')}</td>
            </tr>
        `).join('');
    } catch (error) {
        tbody.innerHTML = `<tr><td colspan="6" class="empty-state">${error.message}</td></tr>`;
    }
}

// --- UTILIDADES ---

function closeModal(id) {
    document.getElementById(id).classList.add('hidden');
}

function showToast(message, type = 'success') {
    const toast = document.getElementById('toast');
    toast.textContent = message;
    toast.className = `toast ${type}`;
    setTimeout(() => {
        toast.className = 'toast hidden';
    }, 4500);
}

function formatSubcategory(sub) {
    const labels = {
        MIX: 'Mixes',
        CREAM: 'Cremas',
        BOXES: 'Cajas',
        FLAVORS: 'Aromas / Aditivos',
        FILM: 'Bobinas / Film',
        OTHER: 'Otros'
    };
    return labels[sub] || sub;
}

function formatMovementType(type) {
    const map = {
        INBOUND: '📥 ENTRADA',
        OUTBOUND: '📤 SALIDA',
        WASTE: '⚠️ MERMA',
        ADJUSTMENT: '⚖️ AJUSTE'
    };
    return map[type] || type;
}

function formatDateTime(isoString) {
    if (!isoString) return '-';
    const date = new Date(isoString);
    return date.toLocaleString('es-ES', {
        day: '2-digit', month: '2-digit', year: 'numeric',
        hour: '2-digit', minute: '2-digit'
    });
}

function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}