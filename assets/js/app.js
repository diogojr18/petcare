function readStorage(key, fallback) {
  try {
    const value = localStorage.getItem(key);
    return value ? JSON.parse(value) : fallback;
  } catch {
    return fallback;
  }
}

function readList(key) {
  const value = readStorage(key, []);
  return Array.isArray(value) ? value : [];
}

const animals = readList('petcare-animals').filter(animal =>
  animal && ['Cão', 'Gato'].includes(animal.species));
const lostAlerts = readList('petcare-lost-alerts');
const storedAppointments = readList('petcare-appointments');
const appointments = [];
const users = readList('petcare-users');
const notifications = readList('petcare-notifications');
const vaccinations = readList('petcare-vaccinations');
const API_BASE = window.location.protocol === 'file:' ? 'http://127.0.0.1:8080' : '';

function apiUrl(path) {
  return `${API_BASE}${path}`;
}

async function responseData(response) {
  const text = await response.text();
  if (!text) return {};
  try {
    return JSON.parse(text);
  } catch {
    throw new Error(response.ok
      ? 'O servidor devolveu uma resposta inválida.'
      : `O servidor recusou o pedido (${response.status} ${response.statusText}).`);
  }
}

function syncAppointments() {
  const validAppointments = storedAppointments.filter(item =>
    item && !String(item.type || '').toLowerCase().includes('desparas')
    && animals.some(animal => animal.name === item.animal));
  appointments.splice(0, appointments.length, ...validAppointments);
}

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, character => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[character]));
}

function showToast(message) {
  const toast = document.querySelector('#toast');
  if (!toast) return;
  toast.textContent = message;
  toast.classList.add('show');
  window.setTimeout(() => toast.classList.remove('show'), 3000);
}

function openModal(id) {
  document.querySelector(`#${id}`)?.classList.add('open');
}

function closeModal(id) {
  document.querySelector(`#${id}`)?.classList.remove('open');
}

function showView(viewName) {
  const role = localStorage.getItem('petcare-role') || 'tutor';
  if (role === 'visitor' && viewName !== 'lost') {
    showToast('Como Visitante, pode consultar apenas animais perdidos.');
    return;
  }
  if (role !== 'administrator' && viewName === 'admin') {
    showToast('Esta área está disponível apenas para administradores.');
    return;
  }

  document.querySelectorAll('.view').forEach(view => view.classList.remove('active-view'));
  document.querySelector(`#${viewName}View`)?.classList.add('active-view');
  document.querySelectorAll('.nav-item').forEach(item =>
    item.classList.toggle('active', item.dataset.view === viewName));

  const titles = {
    dashboard: 'Visão geral', animals: 'Animais', documents: 'Documentos',
    vaccines: 'Vacinas', alerts: 'Alertas', lost: 'Animais perdidos',
    card: 'Cartão digital', reports: 'Relatórios', profile: 'Meu perfil',
    admin: 'Administração', agenda: 'Agenda'
  };
  const pageName = document.querySelector('#pageName');
  if (pageName) pageName.textContent = titles[viewName] || 'PetCare';
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function applyRole(role) {
  localStorage.setItem('petcare-role', role);
  const roleNames = {
    administrator: 'Administrador',
    tutor: 'Tutor',
    visitor: 'Visitante'
  };
  const userName = localStorage.getItem('petcare-user-name') || roleNames[role] || roleNames.tutor;
  document.querySelector('#sessionRole').textContent = roleNames[role];
  document.querySelector('#sessionUserName').textContent = userName;
  document.querySelector('#profileAccessBadge').textContent = `● ${roleNames[role]}`;
  document.querySelector('#profileName').textContent = userName;
  document.querySelector('#profileRole').textContent = roleNames[role];
  document.querySelector('#welcomeName').textContent = userName;
  const initials = userName.split(/\s+/).slice(0, 2).map(part => part[0]).join('').toUpperCase();
  document.querySelector('#profileAvatar').textContent = initials;
  document.querySelectorAll('.user-mini .avatar, .top-actions .avatar').forEach(avatar => {
    avatar.textContent = initials;
  });

  document.querySelectorAll('.nav-item[data-view]').forEach(item => {
    item.hidden = role === 'visitor' ? item.dataset.view !== 'lost'
      : item.dataset.view === 'admin' && role !== 'administrator';
  });
  const secondLabel = document.querySelector('.second-label');
  if (secondLabel) secondLabel.hidden = role === 'visitor';
  const createLostAlert = document.querySelector('#openLostModal');
  if (createLostAlert) createLostAlert.hidden = role === 'visitor';

  closeModal('roleModal');
  if (role === 'visitor') showView('lost');
  else if (role === 'administrator') showView('dashboard');
  else showView('dashboard');
}

function animalCard(animal) {
  const photo = animal.photo
    ? `<img src="${escapeHtml(animal.photo)}" alt="Fotografia de ${escapeHtml(animal.name)}">`
    : `<span>${animal.species === 'Gato' ? '🐈' : '🐕'}</span>`;
  return `<article class="animal-card">
    <div class="animal-card-top">
      <div class="animal-big-avatar ${animal.species === 'Gato' ? 'lilac' : 'orange'}">${photo}</div>
      <div><h3>${escapeHtml(animal.name)}</h3><p>${escapeHtml(animal.breed)} · ${escapeHtml(animal.sex)}</p></div>
    </div>
    <div class="animal-card-line">
      <span>Espécie <strong>${escapeHtml(animal.species)}</strong></span>
      <span>Microchip <strong>${escapeHtml(animal.chip || 'Por atribuir')}</strong></span>
    </div>
    <button class="card-profile-link" type="button" data-animal-profile="${escapeHtml(animal.name)}">Consultar ficha <span>→</span></button>
  </article>`;
}

async function loadAnimals() {
  try {
    const response = await fetch(apiUrl('/api/animals'));
    const data = await responseData(response);
    if (!response.ok) throw new Error(data.error || 'Não foi possível carregar os animais.');
    animals.splice(0, animals.length, ...data);
  } catch (error) {
    showToast(error.message);
  }

  syncAppointments();
  const cards = document.querySelector('#animalCards');
  const pageCards = document.querySelector('#animalCardsPage');
  const html = animals.map(animalCard).join('');
  if (cards) cards.innerHTML = html;
  if (pageCards) pageCards.innerHTML = html || '<p class="subtitle">Não existem animais registados.</p>';

  const count = animals.length;
  const total = document.querySelector('#totalAnimals');
  const navCount = document.querySelector('#animalNavCount');
  const adminCount = document.querySelector('#adminAnimalCount');
  if (total) total.textContent = count;
  if (navCount) navCount.textContent = count;
  if (adminCount) adminCount.textContent = count;

  ['vaccineAnimal', 'appointmentAnimal', 'lostAnimal', 'alertAnimal'].forEach(id => {
    const select = document.querySelector(`#${id}`);
    if (select) select.innerHTML = animals.map(animal =>
      `<option value="${escapeHtml(animal.name)}">${escapeHtml(animal.name)}</option>`).join('');
  });
  renderAppointments();
  renderDashboard();
}

function renderLostAlerts() {
  const container = document.querySelector('#lostView .alert-list');
  if (!container) return;
  if (!lostAlerts.length) {
    container.innerHTML = `<div class="alert-item"><div class="alert-symbol">!</div><div>
      <strong>Nenhum animal perdido registado</strong>
      <p>Os dados sensíveis do tutor não são apresentados publicamente.</p>
    </div></div>`;
    return;
  }
  container.innerHTML = lostAlerts.map(alert => `<div class="alert-item"><div class="alert-symbol">!</div><div>
    <strong>${escapeHtml(alert.animal)} — ${escapeHtml(alert.location)}</strong>
    <p>${escapeHtml(alert.description || 'Animal desaparecido.')}</p>
    <small>${escapeHtml(alert.date)} · Estado: ${escapeHtml(alert.state)}</small>
  </div></div>`).join('');
}

function renderUsers() {
  const list = document.querySelector('#adminUserList');
  if (!list) return;
  list.innerHTML = users.length ? users.map(user => `<div class="admin-user">
    <div class="avatar avatar-blue">${escapeHtml(user.name.slice(0, 2).toUpperCase())}</div>
    <div><strong>${escapeHtml(user.name)}</strong><small>${escapeHtml(user.role)} · ${escapeHtml(user.status)}</small></div>
    <span class="role-pill">${escapeHtml(user.role)}</span>
  </div>`).join('') : '<p class="subtitle">Ainda não existem utilizadores registados.</p>';
  const userCount = document.querySelector('#adminView .detail-list span:first-child b');
  if (userCount) userCount.textContent = users.length;
}

function renderNotifications() {
  const list = document.querySelector('#alertsView .alert-list');
  const indicator = document.querySelector('#openNotifications i');
  if (indicator) indicator.hidden = notifications.length === 0;
  if (!list) return;
  list.innerHTML = notifications.length ? notifications.map(item => `<div class="alert-item">
    <div class="alert-symbol">◷</div><div><strong>${escapeHtml(item.type)} — ${escapeHtml(item.animal)}</strong>
    <p>${escapeHtml(item.date)}</p><small>${escapeHtml(item.method)}</small></div>
  </div>`).join('') : '<p class="subtitle">Ainda não existem notificações.</p>';
}

function renderVaccinations() {
  const table = document.querySelector('#vaccinesView .vaccine-table');
  if (!table) return;
  table.querySelectorAll('.table-row, .empty-state').forEach(row => row.remove());
  if (!vaccinations.length) {
    table.insertAdjacentHTML('beforeend', '<p class="subtitle empty-state">Ainda não existem vacinações registadas.</p>');
  } else {
    table.insertAdjacentHTML('beforeend', vaccinations.map(item => `<div class="table-row">
      <strong>${escapeHtml(item.animal)}</strong><span>${escapeHtml(item.vaccine)} · ${escapeHtml(item.date)}</span>
      <span>${escapeHtml(item.validity || 'Sem validade indicada')}</span><span class="status-pill ok">Registada</span>
    </div>`).join(''));
  }
  const count = document.querySelector('#reportsView .stats-grid .stat-card:nth-child(2) strong');
  if (count) count.textContent = vaccinations.length;
  renderDashboard();
}

function renderAppointments() {
  const timeline = document.querySelector('#agendaView .timeline');
  if (!timeline) return;
  timeline.innerHTML = appointments.length ? appointments.map(item => `<div class="timeline-row">
    <span class="timeline-hour">${escapeHtml(item.time)}</span><div class="timeline-line"></div>
    <div class="consultation green-consult"><div class="consultation-pet">◷</div>
    <div><strong>${escapeHtml(item.animal)} · ${escapeHtml(item.type)}</strong><small>${escapeHtml(item.date)}</small></div>
    </div></div>`).join('') : '<p class="subtitle empty-state">Ainda não existem consultas agendadas.</p>';
  const count = document.querySelector('#agendaView .day-agenda .panel-heading p');
  if (count) count.textContent = `${appointments.length} consulta${appointments.length === 1 ? '' : 's'} agendada${appointments.length === 1 ? '' : 's'}`;
  const reportCount = document.querySelector('#reportsView .stats-grid .stat-card:nth-child(3) strong');
  if (reportCount) reportCount.textContent = appointments.length;
  renderDashboard();
}

function renderDashboard() {
  const statCards = document.querySelectorAll('#dashboardView > .stats-grid .stat-card');
  if (statCards.length < 4) return;

  const month = new Date().toISOString().slice(0, 7);
  const monthVaccinations = vaccinations.filter(item => String(item.date || '').startsWith(month)).length;
  const vaccineCount = statCards[1].querySelector('strong');
  if (vaccineCount) vaccineCount.textContent = monthVaccinations;

  const alertCount = statCards[2].querySelector('strong');
  if (alertCount) alertCount.textContent = notifications.length;
  const alertStatus = statCards[2].querySelector('.warning');
  if (alertStatus) alertStatus.textContent = notifications.length ? 'Requer atenção' : 'Sem alertas pendentes';
  const alertCaption = statCards[2].querySelector('.stat-caption');
  if (alertCaption) alertCaption.textContent = notifications.length ? 'Rever alertas' : 'Tudo em dia';

  const today = new Date().toISOString().slice(0, 10);
  const upcoming = [...appointments]
    .filter(item => item.date && item.time && item.date >= today)
    .sort((a, b) => `${a.date}T${a.time}`.localeCompare(`${b.date}T${b.time}`))[0];
  const nextDate = statCards[3].querySelector('strong');
  const nextTime = statCards[3].querySelector('.stat-caption');
  const nextNote = statCards[3].querySelector('.neutral');
  if (nextDate) nextDate.textContent = upcoming
    ? new Date(`${upcoming.date}T00:00:00`).toLocaleDateString('pt-PT', { day: '2-digit', month: 'short' }).toUpperCase()
    : '—';
  if (nextTime) nextTime.textContent = upcoming ? upcoming.time : '';
  if (nextNote) nextNote.textContent = upcoming ? upcoming.type : 'Sem consultas agendadas';

  const appointmentList = document.querySelector('#dashboardView .appointment-list');
  if (appointmentList) {
    const upcomingAppointments = [...appointments]
      .filter(item => item.date && item.date >= today)
      .sort((a, b) => `${a.date}T${a.time}`.localeCompare(`${b.date}T${b.time}`));
    appointmentList.innerHTML = upcomingAppointments.length ? upcomingAppointments.slice(0, 3).map(item => {
      const animal = animals.find(entry => entry.name === item.animal);
      const date = item.date ? new Date(`${item.date}T00:00:00`) : null;
      const day = date ? String(date.getDate()).padStart(2, '0') : '';
      const month = date ? date.toLocaleDateString('pt-PT', { month: 'short' }).toUpperCase() : '';
      return `<div class="appointment"><div class="date-box"><strong>${escapeHtml(day)}</strong>
        <span>${escapeHtml(month)}</span></div>
        <div class="pet-avatar ${animal?.species === 'Gato' ? 'lilac' : 'orange'}">${animal?.species === 'Gato' ? '🐈' : '🐕'}</div>
        <div class="appointment-info"><strong>${escapeHtml(item.animal)}</strong>
        <span>${escapeHtml(item.type)} · ${escapeHtml(item.time)}</span></div></div>`;
    }).join('') : '<p class="subtitle empty-state">Ainda não existem consultas agendadas.</p>';
  }

  const totalVaccinations = vaccinations.length;
  const now = new Date();
  const expiry = vaccinations.map(item => item.validity ? new Date(`${item.validity}T00:00:00`) : null);
  const valid = expiry.filter(date => date && date >= now).length;
  const expiring = expiry.filter(date => date && date >= now && date <= new Date(now.getTime() + 30 * 86400000)).length;
  const overdue = Math.max(0, totalVaccinations - valid);
  const onTrack = Math.max(0, valid - expiring);
  const percent = totalVaccinations ? Math.round((onTrack / totalVaccinations) * 100) : 0;
  const donut = document.querySelector('#dashboardView .donut');
  if (donut) donut.style.background = `conic-gradient(#6ea88b 0 ${percent}%, #f0d28a ${percent}% ${Math.min(100, percent + (totalVaccinations ? expiring / totalVaccinations * 100 : 0))}%, #f2ddd8 100%)`;
  const donutPercent = document.querySelector('#dashboardView .donut strong');
  if (donutPercent) donutPercent.textContent = `${percent}%`;
  const legend = document.querySelectorAll('#dashboardView .legend b');
  if (legend.length === 3) {
    legend[0].textContent = onTrack;
    legend[1].textContent = expiring;
    legend[2].textContent = overdue;
  }
}

function removeDemonstrationContent() {
  document.querySelector('.sidebar-help')?.remove();
  document.querySelector('.global-search')?.remove();
  document.querySelector('#openTopHelp')?.remove();
  document.querySelector('#helpModal')?.remove();
  document.querySelector('#ownerModal')?.remove();
  document.querySelectorAll('#dashboardView > .stats-grid .positive, #dashboardView > .stats-grid .stat-sparkline')
    .forEach(element => element.remove());
  document.querySelector('#dashboardView > .dashboard-lower')?.remove();
  document.querySelector('.recent-activity')?.remove();

  ['#documentsView .table-row', '#vaccinesView .table-row'].forEach(selector => {
    document.querySelectorAll(selector).forEach(row => row.remove());
  });
  document.querySelectorAll('#documentsView .vaccine-table, #vaccinesView .vaccine-table')
    .forEach(table => table.insertAdjacentHTML('beforeend',
      '<p class="subtitle empty-state">Ainda não existem registos.</p>'));

  const cards = document.querySelector('#cardView .admin-grid');
  if (cards) cards.innerHTML = '<p class="subtitle">Ainda não existem cartões digitais registados.</p>';
  const reportsAnimals = document.querySelector('#reportsView .stats-grid .stat-card:first-child strong');
  if (reportsAnimals) reportsAnimals.id = 'reportAnimalCount';
  const vaccineCount = document.querySelector('#reportsView .stats-grid .stat-card:nth-child(2) strong');
  const appointmentCount = document.querySelector('#reportsView .stats-grid .stat-card:nth-child(3) strong');
  if (vaccineCount) vaccineCount.textContent = '0';
  if (appointmentCount) appointmentCount.textContent = '0';

  document.querySelector('.alert-count')?.remove();

  const appointmentType = document.querySelector('#appointmentForm input[name="type"]');
  if (appointmentType) {
    const typeSelect = document.createElement('select');
    typeSelect.name = 'type';
    typeSelect.required = true;
    typeSelect.innerHTML = '<option value="consulta">Consulta</option><option value="vacinacao">Vacinação</option>';
    appointmentType.replaceWith(typeSelect);
  }
  document.querySelector('#appointmentForm input[name="date"]')?.removeAttribute('value');
  const vaccineValidity = document.querySelector('#vaccineForm input[name="nextDate"]');
  if (vaccineValidity) {
    vaccineValidity.name = 'validity';
    vaccineValidity.closest('label').firstChild.textContent = 'Data de validade';
  }
  const alertType = document.querySelector('#alertForm input[name="type"]');
  if (alertType) {
    const typeSelect = document.createElement('select');
    typeSelect.name = 'type';
    typeSelect.required = true;
    typeSelect.innerHTML = '<option value="vacina">Vacinação</option><option value="consulta">Consulta</option><option value="medicacao">Medicação</option>';
    alertType.replaceWith(typeSelect);
  }

  const dashboardDate = document.querySelector('#dashboardView .eyebrow');
  if (dashboardDate) {
    dashboardDate.textContent = new Date().toLocaleDateString('pt-PT', {
      weekday: 'long', day: '2-digit', month: 'long', year: 'numeric'
    }).toUpperCase();
  }
}

document.querySelectorAll('[data-view]').forEach(button => {
  button.addEventListener('click', () => showView(button.dataset.view));
});

document.querySelector('#roleSwitcher')?.addEventListener('click', () => openModal('roleModal'));
document.querySelector('#selectAdminRole')?.addEventListener('click', () => applyRole('administrator'));
document.querySelector('#selectTutorRole')?.addEventListener('click', () => applyRole('tutor'));
document.querySelector('#selectVisitorRole')?.addEventListener('click', () => applyRole('visitor'));

document.querySelectorAll('[data-close-modal]').forEach(button => {
  button.addEventListener('click', () => closeModal(button.dataset.closeModal));
});
document.querySelectorAll('.modal-backdrop').forEach(backdrop => {
  backdrop.addEventListener('click', event => {
    if (event.target === backdrop) backdrop.classList.remove('open');
  });
});

document.querySelector('#openAnimalModal2')?.addEventListener('click', () => openModal('animalModal'));
document.querySelector('#closeAnimalModal')?.addEventListener('click', () => closeModal('animalModal'));
document.querySelector('#cancelAnimal')?.addEventListener('click', () => closeModal('animalModal'));

document.querySelector('#animalForm')?.addEventListener('submit', async event => {
  event.preventDefault();
  const form = new FormData(event.target);
  const data = {
    name: form.get('name'), species: form.get('species'), breed: form.get('breed'),
    sex: form.get('sex'), birth: form.get('birth'), photo: ''
  };
  if (!['Cão', 'Gato'].includes(data.species)) {
    showToast('Só é possível registar cães ou gatos.');
    return;
  }

  try {
    const response = await fetch(apiUrl('/api/animals'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    const result = await responseData(response);
    if (!response.ok) throw new Error(result.error || 'Não foi possível guardar o animal.');
    closeModal('animalModal');
    event.target.reset();
    await loadAnimals();
    showToast('Animal registado na base de dados.');
  } catch (error) {
    showToast(error.message);
  }
});

document.querySelector('#microchipForm')?.addEventListener('submit', async event => {
  event.preventDefault();
  const form = new FormData(event.target);
  const animal = animals.find(item => item.name === form.get('animal'));
  if (!animal?.id) {
    showToast('O animal precisa de estar guardado na base de dados.');
    return;
  }
  try {
    const response = await fetch(apiUrl(`/api/animals/${animal.id}/microchip`), {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ chip: form.get('chip') })
    });
    const result = await responseData(response);
    if (!response.ok) throw new Error(result.error || 'Não foi possível associar o microchip.');
    animal.chip = form.get('chip');
    closeModal('microchipModal');
    await loadAnimals();
    showToast('Microchip associado ao animal.');
  } catch (error) {
    showToast(error.message);
  }
});

document.querySelector('#vaccineForm')?.addEventListener('submit', event => {
  event.preventDefault();
  const form = new FormData(event.target);
  vaccinations.push({
    animal: form.get('animal'),
    vaccine: form.get('vaccine'),
    date: form.get('date'),
    validity: form.get('validity')
  });
  localStorage.setItem('petcare-vaccinations', JSON.stringify(vaccinations));
  renderVaccinations();
  closeModal('vaccineModal');
  event.target.reset();
  showToast('Vacinação registada.');
});

document.querySelector('#appointmentForm')?.addEventListener('submit', event => {
  event.preventDefault();
  const form = new FormData(event.target);
  const appointment = {
    animal: form.get('animal'), type: form.get('type'),
    date: form.get('date'), time: form.get('time')
  };
  appointments.push(appointment);
  storedAppointments.push(appointment);
  localStorage.setItem('petcare-appointments', JSON.stringify(storedAppointments));
  renderAppointments();
  closeModal('appointmentModal');
  event.target.reset();
  showToast('Consulta agendada.');
});

document.querySelector('#lostForm')?.addEventListener('submit', event => {
  event.preventDefault();
  const form = new FormData(event.target);
  lostAlerts.push({
    animal: form.get('lostAnimal'), date: form.get('date'),
    location: form.get('location'), description: form.get('description'), state: 'ativo'
  });
  localStorage.setItem('petcare-lost-alerts', JSON.stringify(lostAlerts));
  renderLostAlerts();
  closeModal('lostModal');
  event.target.reset();
  showToast('Alerta de desaparecimento criado.');
});

document.querySelector('#openUserModal')?.addEventListener('click', () => openModal('userModal'));
document.querySelector('#userForm')?.addEventListener('submit', event => {
  event.preventDefault();
  const form = new FormData(event.target);
  const email = String(form.get('email')).trim().toLowerCase();
  if (users.some(user => user.email === email)) {
    showToast('Já existe um utilizador com este email.');
    return;
  }
  users.push({
    name: String(form.get('name')).trim(),
    email,
    role: form.get('role'),
    status: form.get('status')
  });
  localStorage.setItem('petcare-users', JSON.stringify(users));
  renderUsers();
  closeModal('userModal');
  event.target.reset();
  showToast('Utilizador adicionado.');
});

document.querySelector('#alertForm')?.addEventListener('submit', event => {
  event.preventDefault();
  const form = new FormData(event.target);
  notifications.push({
    animal: form.get('animal'),
    type: form.get('type'),
    date: form.get('date'),
    method: form.get('method')
  });
  localStorage.setItem('petcare-notifications', JSON.stringify(notifications));
  renderNotifications();
  closeModal('alertModal');
  event.target.reset();
  showToast('Lembrete criado.');
});

document.querySelector('#openLostModal')?.addEventListener('click', () => openModal('lostModal'));
document.querySelector('#newAppointment')?.addEventListener('click', () => openModal('appointmentModal'));
document.querySelector('#quickAppointment')?.addEventListener('click', () => openModal('appointmentModal'));
document.querySelector('#quickVaccine')?.addEventListener('click', () => openModal('vaccineModal'));
document.querySelector('#quickAlert')?.addEventListener('click', () => openModal('alertModal'));
document.querySelector('#openNotifications')?.addEventListener('click', () => showView('alerts'));
document.querySelector('#dashboardView .appointments .text-button')?.addEventListener('click', () => showView('agenda'));
document.querySelector('#vaccinesView .page-heading .primary-button')?.addEventListener('click', () => openModal('vaccineModal'));
document.querySelector('#alertsView .page-heading .primary-button')?.addEventListener('click', () => openModal('alertModal'));

document.addEventListener('click', event => {
  const profileButton = event.target.closest('[data-animal-profile]');
  if (!profileButton) return;
  const animal = animals.find(item => item.name === profileButton.dataset.animalProfile);
  if (!animal) return;
  const content = document.querySelector('#animalDetailsContent');
  content.innerHTML = `<div class="profile-header">
    <div><p class="eyebrow">FICHA DO ANIMAL</p><h2>${escapeHtml(animal.name)}</h2>
    <p>${escapeHtml(animal.species)} · ${escapeHtml(animal.breed)} · ${escapeHtml(animal.sex)}</p></div>
  </div><div class="detail-list">
    <span>Data de nascimento <b>${escapeHtml(animal.birth || 'Não indicada')}</b></span>
    <span>Microchip <b>${escapeHtml(animal.chip || 'Por atribuir')}</b></span>
    <span>Estado <b>${escapeHtml(animal.status || 'Ativo')}</b></span>
  </div><div class="profile-actions">
    <button class="outline-button" type="button" data-associate-chip="${escapeHtml(animal.name)}">Associar microchip</button>
  </div>`;
  openModal('animalDetailsModal');
});

document.addEventListener('click', event => {
  const chipButton = event.target.closest('[data-associate-chip]');
  if (!chipButton) return;
  const animal = animals.find(item => item.name === chipButton.dataset.associateChip);
  if (!animal?.id) {
    showToast('O animal precisa de estar guardado na base de dados.');
    return;
  }
  document.querySelector('#microchipAnimal').value = animal.name;
  document.querySelector('#microchipValue').value = animal.chip === 'Por atribuir' ? '' : animal.chip;
  closeModal('animalDetailsModal');
  openModal('microchipModal');
});

const storedRole = localStorage.getItem('petcare-role');
const initialRole = storedRole === 'admin' ? 'administrator'
  : storedRole === 'vet' || !storedRole ? 'tutor' : storedRole;
removeDemonstrationContent();
applyRole(initialRole);
renderUsers();
renderNotifications();
renderLostAlerts();
renderVaccinations();
renderAppointments();
loadAnimals();
