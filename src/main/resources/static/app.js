const api = {
    async get(url) { return handle(await fetch(url)); },
    async post(url, body) { return handle(await fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) })); },
    async put(url, body) { return handle(await fetch(url, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) })); },
    async del(url) { return handle(await fetch(url, { method: 'DELETE' })); }
};

async function handle(res) {
    if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.message || `Request failed (${res.status})`);
    }
    if (res.status === 204) return null;
    return res.json();
}

function toast(msg, isError = false) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.className = 'toast' + (isError ? ' error' : '');
    clearTimeout(el._t);
    el._t = setTimeout(() => (el.className = 'toast hidden'), 3500);
}

document.querySelectorAll('.tab').forEach(btn => {
    btn.addEventListener('click', () => {
        document.querySelectorAll('.tab').forEach(b => b.classList.remove('active'));
        document.querySelectorAll('.tab-panel').forEach(p => p.classList.remove('active'));
        btn.classList.add('active');
        document.getElementById('tab-' + btn.dataset.tab).classList.add('active');
        if (btn.dataset.tab === 'dashboard') loadDashboard();
        if (btn.dataset.tab === 'products') loadProducts();
        if (btn.dataset.tab === 'categories') loadCategories();
        if (btn.dataset.tab === 'suppliers') loadSuppliers();
    });
});

function openModal(id) { document.getElementById(id).classList.remove('hidden'); }
function closeModal(id) { document.getElementById(id).classList.add('hidden'); }

async function errorBoundary(fn) {
    try { await fn(); } catch (e) { toast(e.message, true); }
}

/* ---------------- Dashboard ---------------- */
async function loadDashboard() {
    await errorBoundary(async () => {
        const s = await api.get('/api/dashboard/stats');
        document.getElementById('statCards').innerHTML = `
            <div class="stat-card primary"><div class="label">Total Products</div><div class="value">${s.totalProducts}</div></div>
            <div class="stat-card warn"><div class="label">Low Stock Alerts</div><div class="value">${s.lowStockCount}</div></div>
            <div class="stat-card"><div class="label">Units on Hand</div><div class="value">${s.totalUnits}</div></div>
            <div class="stat-card"><div class="label">Inventory Value</div><div class="value">$${Number(s.inventoryValue).toLocaleString(undefined, { minimumFractionDigits: 2 })}</div></div>`;

        const lowHtml = s.recentTransactions.length ? '' : '<tr><td colspan="3" class="empty">No data</td></tr>';
        document.getElementById('lowStockTable').innerHTML = await loadLowStock() || lowHtml;
        document.getElementById('recentTransactionsTable').innerHTML = s.recentTransactions.length
            ? `<tr><th>Product</th><th>Type</th><th>Qty</th><th>When</th></tr>` +
              s.recentTransactions.map(t =>
                `<tr><td>${t.product.name}</td><td><span class="badge ${t.type === 'IN' ? 'in' : t.type === 'OUT' ? 'out' : 'adj'}">${t.type}</span></td>
                 <td>${t.quantity}</td><td>${new Date(t.createdAt).toLocaleString()}</td></tr>`).join('')
            : '<tr><td colspan="4" class="empty">No transactions yet</td></tr>';
    });
}

async function loadLowStock() {
    const products = await api.get('/api/products?lowStock=true');
    return products.length
        ? `<tr><th>Product</th><th>SKU</th><th>Qty</th><th>Reorder</th></tr>` +
          products.map(p =>
            `<tr><td>${p.name}</td><td>${p.sku}</td><td><span class="badge low">${p.quantityOnHand}</span></td><td>${p.reorderLevel}</td></tr>`).join('')
        : '<tr><td colspan="4" class="empty">No low-stock products</td></tr>';
}

/* ---------------- Products ---------------- */
let productFilters = { name: '', categoryId: '' };

async function loadProducts() {
    await errorBoundary(async () => {
        const params = new URLSearchParams();
        if (productFilters.name) params.set('name', productFilters.name);
        if (productFilters.categoryId) params.set('categoryId', productFilters.categoryId);
        const products = await api.get('/api/products?' + params.toString());
        document.getElementById('productsTable').innerHTML = products.length
            ? `<tr><th>SKU</th><th>Name</th><th>Category</th><th>Supplier</th><th>Price</th>
                <th>Stock</th><th>Status</th><th>Actions</th></tr>` +
              products.map(p => `
                <tr>
                    <td>${p.sku}</td>
                    <td><strong>${p.name}</strong></td>
                    <td>${p.category.name}</td>
                    <td>${p.supplier.name}</td>
                    <td>$${p.price}</td>
                    <td>${p.quantityOnHand} / reorder ${p.reorderLevel}</td>
                    <td><span class="badge ${p.quantityOnHand <= p.reorderLevel ? 'low' : 'ok'}">${p.quantityOnHand <= p.reorderLevel ? 'REORDER' : 'OK'}</span></td>
                    <td>
                        <button class="btn small" onclick="openStockModal(${p.id},'${p.name}',${p.quantityOnHand})" title="Stock in">+</button>
                        <button class="btn small" onclick="openStockOutModal(${p.id},'${p.name}',${p.quantityOnHand})" title="Stock out">-</button>
                        <button class="btn small" onclick="openProductModal(${p.id})">Edit</button>
                        <button class="btn small danger" onclick="deleteProduct(${p.id})">Del</button>
                    </td>
                </tr>`).join('')
            : '<tr><td class="empty">No products found</td></tr>';
    });
}

document.getElementById('productSearch').addEventListener('input', e => {
    productFilters.name = e.target.value;
    loadProducts();
});

async function openProductModal(id) {
    await errorBoundary(async () => {
        const [categories, suppliers] = await Promise.all([
            api.get('/api/categories'), api.get('/api/suppliers')]);
        document.getElementById('pCategory').innerHTML =
            categories.map(c => `<option value="${c.id}">${c.name}</option>`).join('');
        document.getElementById('pSupplier').innerHTML =
            suppliers.map(s => `<option value="${s.id}">${s.name}</option>`).join('');

        document.getElementById('productModalTitle').textContent = id ? 'Edit Product' : 'Add Product';
        document.getElementById('productId').value = id || '';
        ['pSku', 'pName', 'pDescription', 'pPrice', 'pReorder', 'pCategory', 'pSupplier']
            .forEach(elm => (document.getElementById(elm).value = ''));
        if (id) {
            const p = await api.get('/api/products/' + id);
            document.getElementById('pSku').value = p.sku;
            document.getElementById('pName').value = p.name;
            document.getElementById('pDescription').value = p.description || '';
            document.getElementById('pPrice').value = p.price;
            document.getElementById('pReorder').value = p.reorderLevel;
            document.getElementById('pCategory').value = p.category.id;
            document.getElementById('pSupplier').value = p.supplier.id;
        }
        openModal('productModal');
    });
}

async function saveProduct() {
    await errorBoundary(async () => {
        const body = {
            sku: document.getElementById('pSku').value,
            name: document.getElementById('pName').value,
            description: document.getElementById('pDescription').value,
            price: document.getElementById('pPrice').value,
            reorderLevel: document.getElementById('pReorder').value,
            categoryId: document.getElementById('pCategory').value,
            supplierId: document.getElementById('pSupplier').value
        };
        const id = document.getElementById('productId').value;
        if (id) await api.put('/api/products/' + id, body);
        else await api.post('/api/products', body);
        closeModal('productModal');
        toast(id ? 'Product updated' : 'Product created');
        loadProducts();
        loadDashboard();
    });
}

async function deleteProduct(id) {
    if (!confirm('Delete this product?')) return;
    await errorBoundary(async () => {
        await api.del('/api/products/' + id);
        toast('Product deleted');
        loadProducts();
        loadDashboard();
    });
}

let stockAction = 'IN';

function openStockModal(id, name, qty) {
    stockAction = 'IN';
    document.getElementById('stockModalTitle').textContent = `Stock In: ${name}`;
    document.getElementById('stockProductId').value = id;
    document.getElementById('sQuantity').value = '';
    document.getElementById('sReason').value = '';
    document.getElementById('stockModalOk').textContent = 'Stock In';
    openModal('stockModal');
}

function openStockOutModal(id, name, qty) {
    stockAction = 'OUT';
    document.getElementById('stockModalTitle').textContent = `Stock Out: ${name} (available: ${qty})`;
    document.getElementById('stockProductId').value = id;
    document.getElementById('sQuantity').value = '';
    document.getElementById('sReason').value = '';
    document.getElementById('stockModalOk').textContent = 'Stock Out';
    openModal('stockModal');
}

async function submitStock() {
    await errorBoundary(async () => {
        const id = document.getElementById('stockProductId').value;
        const body = {
            quantity: document.getElementById('sQuantity').value,
            reason: document.getElementById('sReason').value
        };
        await api.post(`/api/products/${id}/stock-${stockAction.toLowerCase()}`, body);
        closeModal('stockModal');
        toast('Stock updated');
        loadProducts();
        loadDashboard();
    });
}

/* ---------------- Categories ---------------- */
async function loadCategories() {
    await errorBoundary(async () => {
        const cats = await api.get('/api/categories');
        document.getElementById('categoriesTable').innerHTML = cats.length
            ? `<tr><th>Name</th><th>Description</th><th>Created</th><th>Actions</th></tr>` +
              cats.map(c => `
                <tr>
                    <td><strong>${c.name}</strong></td>
                    <td>${c.description || '-'}</td>
                    <td>${new Date(c.createdAt).toLocaleDateString()}</td>
                    <td>
                        <button class="btn small" onclick='openCategoryModal(${JSON.stringify(c)})'>Edit</button>
                        <button class="btn small danger" onclick="deleteCategory(${c.id})">Del</button>
                    </td>
                </tr>`).join('')
            : '<tr><td class="empty">No categories</td></tr>';
    });
}

function openCategoryModal(cat) {
    document.getElementById('categoryModalTitle').textContent = cat ? 'Edit Category' : 'Add Category';
    document.getElementById('categoryId').value = cat ? cat.id : '';
    document.getElementById('cName').value = cat ? cat.name : '';
    document.getElementById('cDescription').value = cat ? cat.description || '' : '';
    openModal('categoryModal');
}

async function saveCategory() {
    await errorBoundary(async () => {
        const body = {
            name: document.getElementById('cName').value,
            description: document.getElementById('cDescription').value
        };
        const id = document.getElementById('categoryId').value;
        if (id) await api.put('/api/categories/' + id, body);
        else await api.post('/api/categories', body);
        closeModal('categoryModal');
        toast(id ? 'Category updated' : 'Category created');
        loadCategories();
    });
}

async function deleteCategory(id) {
    if (!confirm('Delete this category?')) return;
    await errorBoundary(async () => {
        await api.del('/api/categories/' + id);
        toast('Category deleted');
        loadCategories();
    });
}

/* ---------------- Suppliers ---------------- */
async function loadSuppliers() {
    await errorBoundary(async () => {
        const suppliers = await api.get('/api/suppliers');
        document.getElementById('suppliersTable').innerHTML = suppliers.length
            ? `<tr><th>Name</th><th>Contact</th><th>Email</th><th>Phone</th><th>Actions</th></tr>` +
              suppliers.map(s => `
                <tr>
                    <td><strong>${s.name}</strong></td>
                    <td>${s.contactPerson || '-'}</td>
                    <td>${s.email || '-'}</td>
                    <td>${s.phone || '-'}</td>
                    <td>
                        <button class="btn small" onclick='openSupplierModal(${JSON.stringify(s)})'>Edit</button>
                        <button class="btn small danger" onclick="deleteSupplier(${s.id})">Del</button>
                    </td>
                </tr>`).join('')
            : '<tr><td class="empty">No suppliers</td></tr>';
    });
}

function openSupplierModal(sup) {
    document.getElementById('supplierModalTitle').textContent = sup ? 'Edit Supplier' : 'Add Supplier';
    document.getElementById('supplierId').value = sup ? sup.id : '';
    document.getElementById('sName').value = sup ? sup.name : '';
    document.getElementById('sContact').value = sup ? sup.contactPerson || '' : '';
    document.getElementById('sEmail').value = sup ? sup.email || '' : '';
    document.getElementById('sPhone').value = sup ? sup.phone || '' : '';
    document.getElementById('sAddress').value = sup ? sup.address || '' : '';
    openModal('supplierModal');
}

async function saveSupplier() {
    await errorBoundary(async () => {
        const body = {
            name: document.getElementById('sName').value,
            contactPerson: document.getElementById('sContact').value,
            email: document.getElementById('sEmail').value,
            phone: document.getElementById('sPhone').value,
            address: document.getElementById('sAddress').value
        };
        const id = document.getElementById('supplierId').value;
        if (id) await api.put('/api/suppliers/' + id, body);
        else await api.post('/api/suppliers', body);
        closeModal('supplierModal');
        toast(id ? 'Supplier updated' : 'Supplier created');
        loadSuppliers();
    });
}

async function deleteSupplier(id) {
    if (!confirm('Delete this supplier?')) return;
    await errorBoundary(async () => {
        await api.del('/api/suppliers/' + id);
        toast('Supplier deleted');
        loadSuppliers();
    });
}

loadDashboard();