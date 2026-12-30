/**
 * Reusable Campus Modules: Announcements, Events (+QR Check-In +Certificates),
 * Interactive Campus Map (Leaflet), Clubs & Sports, Library, Placements.
 */
const CC_CAMPUS = (() => {
  const esc = CC_UI.esc;

  async function renderAnnouncements(el, canPost = false, isAdmin = false) {
    CC_UI.loading(el);
    const res = await CC_API.get('/campus/announcements?size=30');
    el.innerHTML = `
      <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div class="d-flex gap-2">
          <input id="ann-q" class="form-control form-control-sm" placeholder="Search notices..." style="width:220px;">
          <select id="ann-cat" class="form-select form-select-sm" style="width:160px;">
            <option value="">All Categories</option><option>GENERAL</option><option>DEPARTMENT</option><option>EXAMINATION</option><option>HOLIDAY</option><option>PLACEMENT</option><option>ALERT</option>
          </select>
          <button id="ann-go" class="btn btn-sm btn-outline-primary">Filter</button>
        </div>
        ${canPost ? `<button id="ann-new" class="btn btn-cc-primary btn-sm"><i class="bi bi-megaphone me-1"></i>Publish Notice</button>` : ''}
      </div>
      <div id="ann-list" class="d-grid gap-3">${annCards(res.content, isAdmin)}</div>`;

    const bind = () => {
      el.querySelectorAll('.ann-edit').forEach(b => b.onclick = () => {
        const a = res.content.find(x => x.id === Number(b.dataset.id));
        if (!a) return;
        CC_UI.openModal('Edit Announcement', `
          <form id="ann-eform" class="d-grid gap-2">
            <div><label class="form-label small">Title *</label><input name="title" class="form-control" value="${esc(a.title)}" required></div>
            <div class="row g-2">
              <div class="col-6"><label class="form-label small">Category</label><select name="category" class="form-select">${['GENERAL','DEPARTMENT','CLASS','EXAMINATION','HOLIDAY','PLACEMENT','ALERT'].map(c=>`<option ${a.category===c?'selected':''}>${c}</option>`).join('')}</select></div>
              <div class="col-6"><label class="form-label small">Priority</label><select name="priority" class="form-select">${['NORMAL','HIGH','URGENT'].map(p=>`<option ${a.priority===p?'selected':''}>${p}</option>`).join('')}</select></div>
            </div>
            <div><label class="form-label small">Content *</label><textarea name="content" rows="4" class="form-control" required>${esc(a.content)}</textarea></div>
            ${isAdmin ? `<div class="form-check"><input class="form-check-input" type="checkbox" name="pinned" value="true" id="pinEChk" ${a.pinned?'checked':''}><label class="form-check-label small" for="pinEChk">Pin to top</label></div>` : ''}
            <button type="submit" class="btn btn-cc-primary mt-2">Save Changes</button>
          </form>`, (m, close) => {
          m.querySelector('#ann-eform').onsubmit = async (e) => {
            e.preventDefault();
            const body = Object.fromEntries(new FormData(e.target));
            if (isAdmin) body.pinned = m.querySelector('#pinEChk').checked;
            try { await CC_API.put(`/campus/announcements/${a.id}`, body); CC_UI.toast('Updated!', 'success'); close(); renderAnnouncements(el, canPost, isAdmin); }
            catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      });
      el.querySelectorAll('.ann-read').forEach(b => b.onclick = async () => {
        await CC_API.post(`/campus/announcements/${b.dataset.id}/read`, {});
        CC_UI.toast('Marked as read', 'success'); renderAnnouncements(el, canPost, isAdmin);
      });
      el.querySelectorAll('.ann-del').forEach(b => b.onclick = async () => {
        if (!await CC_UI.confirmDialog('Delete Notice', 'Remove this announcement?')) return;
        await CC_API.del(`/campus/announcements/${b.dataset.id}`);
        CC_UI.toast('Deleted', 'success'); renderAnnouncements(el, canPost, isAdmin);
      });
    };
    bind();
    document.getElementById('ann-go').onclick = async () => {
      const q = document.getElementById('ann-q').value;
      const cat = document.getElementById('ann-cat').value;
      const d = await CC_API.get(`/campus/announcements?q=${encodeURIComponent(q)}${cat ? '&category='+cat : ''}`);
      document.getElementById('ann-list').innerHTML = annCards(d.content, isAdmin); bind();
    };
    if (canPost) {
      document.getElementById('ann-new').onclick = () => CC_UI.openModal('Publish Announcement', `
        <form id="ann-form" class="d-grid gap-2">
          <div><label class="form-label small">Title *</label><input name="title" class="form-control" required></div>
          <div class="row g-2">
            <div class="col-6"><label class="form-label small">Category</label><select name="category" class="form-select"><option>GENERAL</option><option>DEPARTMENT</option><option>CLASS</option><option>EXAMINATION</option><option>HOLIDAY</option><option>PLACEMENT</option><option>ALERT</option></select></div>
            <div class="col-6"><label class="form-label small">Priority</label><select name="priority" class="form-select"><option>NORMAL</option><option>HIGH</option><option>URGENT</option></select></div>
          </div>
          <div><label class="form-label small">Content *</label><textarea name="content" rows="4" class="form-control" required></textarea></div>
          <div><label class="form-label small">PDF Attachment (optional)</label><input type="file" name="file" class="form-control" accept=".pdf,.doc,.docx"></div>
          ${isAdmin ? `<div class="form-check"><input class="form-check-input" type="checkbox" name="pinned" value="true" id="pinChk"><label class="form-check-label small" for="pinChk">Pin to top</label></div>` : ''}
          <button type="submit" class="btn btn-cc-primary mt-2">Publish Notice</button>
        </form>`, (m, close) => {
        m.querySelector('#ann-form').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.upload('/campus/announcements', new FormData(e.target)); CC_UI.toast('Notice published!', 'success'); close(); renderAnnouncements(el, canPost, isAdmin); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    }
  }

  function annCards(list, isAdmin) {
    if (!list.length) return CC_UI.empty('bi-megaphone', 'No announcements yet');
    return list.map(a => `<div class="cc-card">
      <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
        <div class="d-flex flex-wrap gap-1">${a.pinned ? CC_UI.badge('PINNED','danger') : ''} ${CC_UI.badge(a.category,'info')} ${CC_UI.statusBadge(a.priority)} ${!a.read ? CC_UI.badge('UNREAD','warning') : ''}</div>
        <div class="small text-muted">${CC_UI.fmtDate(a.createdAt)}</div>
      </div>
      <h6 class="fw-bold mb-1">${esc(a.title)}</h6>
      <p class="small text-muted mb-2">${esc(a.content)}</p>
      <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 small">
        <span class="text-muted">By ${esc(a.authorName)} (${esc(a.authorRole)}) · ${esc(a.departmentName)}</span>
        <div class="d-flex gap-2">
          ${a.hasAttachment ? `<a href="/api/v1/campus/announcements/${a.id}/attachment" class="btn btn-sm btn-outline-secondary py-0"><i class="bi bi-paperclip"></i> PDF</a>` : ''}
          ${!a.read ? `<button class="btn btn-sm btn-outline-success py-0 ann-read" data-id="${a.id}">Mark Read</button>` : ''}
          ${isAdmin ? `<button class="btn btn-sm btn-outline-primary py-0 ann-edit" data-id="${a.id}"><i class="bi bi-pencil"></i> Edit</button> <button class="btn btn-sm btn-outline-danger py-0 ann-del" data-id="${a.id}"><i class="bi bi-trash"></i></button>` : ''}
        </div>
      </div>
    </div>`).join('');
  }

  async function renderEvents(el, canManage = false) {
    CC_UI.loading(el);
    const res = await CC_API.get('/campus/events?size=30');
    el.innerHTML = `
      <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h5 class="fw-bold mb-0">Campus Events & Workshops</h5>
        <div class="d-flex gap-2">
          ${canManage ? `<button id="evt-checkin" class="btn btn-cc-teal btn-sm"><i class="bi bi-qr-code-scan me-1"></i>QR Check-In</button>
            <button id="evt-new" class="btn btn-cc-primary btn-sm"><i class="bi bi-plus-lg me-1"></i>Create Event</button>` : ''}
        </div>
      </div>
      <div class="row g-3">${res.content.length ? res.content.map(e => `
        <div class="col-md-6 col-xl-4"><div class="cc-card h-100 d-flex flex-column">
          <div class="d-flex justify-content-between mb-2">${CC_UI.badge(e.category,'teal')} ${e.teamEvent ? CC_UI.badge('TEAM EVENT','info') : ''}</div>
          <h6 class="fw-bold">${esc(e.title)}</h6>
          <p class="small text-muted flex-grow-1">${esc(e.description)}</p>
          <div class="small text-muted mb-2"><i class="bi bi-calendar3 me-1"></i>${CC_UI.fmtDateTime(e.eventDate)}<br><i class="bi bi-geo-alt me-1"></i>${esc(e.venue)}<br><i class="bi bi-people me-1"></i>${e.registeredCount}${e.maxParticipants ? ' / '+e.maxParticipants : ''} registered</div>
          <div class="d-flex flex-wrap gap-2 mt-auto">
            ${e.registered ? `
              <button class="btn btn-sm btn-outline-primary evt-qr" data-reg="${e.registrationId}" data-tok="${esc(e.qrCodeToken)}" data-title="${esc(e.title)}"><i class="bi bi-qr-code"></i> QR Pass</button>
              ${e.certificateCode ? `<button class="btn btn-sm btn-outline-success evt-cert" data-title="${esc(e.title)}" data-code="${esc(e.certificateCode)}" data-date="${esc(e.eventDate)}"><i class="bi bi-award"></i> Certificate</button>` : CC_UI.badge('Registered','success')}
            ` : `<button class="btn btn-sm btn-cc-primary evt-reg" data-id="${e.id}" data-team="${e.teamEvent}">Register Now</button>`}
            ${canManage ? `<button class="btn btn-sm btn-outline-dark evt-parts" data-id="${e.id}" data-title="${esc(e.title)}">Participants</button>
              <button class="btn btn-sm btn-outline-primary evt-edit" data-id="${e.id}"><i class="bi bi-pencil"></i> Edit</button>
              <button class="btn btn-sm btn-outline-danger evt-del" data-id="${e.id}"><i class="bi bi-trash"></i></button>` : ''}
          </div>
        </div></div>`).join('') : `<div class="col-12">${CC_UI.empty('bi-calendar-event','No upcoming events')}</div>`}</div>`;

    el.querySelectorAll('.evt-reg').forEach(b => b.onclick = async () => {
      let body = {};
      if (b.dataset.team === 'true') {
        const tn = prompt('Enter Team Name (optional):') || '';
        const tm = prompt('Enter Team Members (comma-separated):') || '';
        body = { teamName: tn, teamMembers: tm };
      }
      try { await CC_API.post(`/campus/events/${b.dataset.id}/register`, body); CC_UI.toast('Registered! QR pass generated.', 'success'); renderEvents(el, canManage); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    });
    el.querySelectorAll('.evt-qr').forEach(b => b.onclick = () => CC_UI.openModal('Event QR Pass — ' + b.dataset.title, `
      <div class="text-center"><img src="/api/v1/campus/events/registrations/${b.dataset.reg}/qr" alt="QR Code" class="img-fluid border rounded p-2 mb-2">
        <div class="fw-bold small">Token: <code>${esc(b.dataset.tok)}</code></div>
        <p class="small text-muted mt-2 mb-0">Show this QR pass at the venue check-in desk to receive your participation certificate.</p></div>`));
    el.querySelectorAll('.evt-cert').forEach(b => b.onclick = () => {
      const u = CC_API.getUser() || {};
      CC_UI.openModal('Participation Certificate', `
        <div class="p-4 text-center border border-3 border-primary rounded-3 bg-light">
          <div class="small text-uppercase text-muted fw-bold">CampusConnect Certificate of Participation</div>
          <h3 class="fw-bold mt-3 mb-2" style="color:var(--cc-navy);">${esc(u.fullName || 'Participant')}</h3>
          <p class="mb-2">has actively participated in</p>
          <h5 class="fw-bold text-primary">${esc(b.dataset.title)}</h5>
          <div class="small text-muted mt-3">Date: ${CC_UI.fmtDate(b.dataset.date)} · Verification Code: <code>${esc(b.dataset.code)}</code></div>
        </div>
        <button class="btn btn-cc-primary btn-sm mt-3 w-100" onclick="window.print()"><i class="bi bi-printer me-1"></i>Print / Save PDF</button>`, null, 'modal-lg');
    });
    el.querySelectorAll('.evt-parts').forEach(b => b.onclick = async () => {
      const list = await CC_API.get(`/campus/events/${b.dataset.id}/participants`);
      CC_UI.openModal('Participants: ' + b.dataset.title, list.length ? `<table class="table table-sm"><thead><tr><th>Name</th><th>Team</th><th>QR Token</th><th>Status</th></tr></thead>
        <tbody>${list.map(p=>`<tr><td>${esc(p.name)}<br><small class="text-muted">${esc(p.email)}</small></td><td>${esc(p.teamName||'-')}</td><td><code class="small">${esc(p.qrCodeToken)}</code></td><td>${p.checkedIn?CC_UI.badge('Checked In','success'):CC_UI.badge('Pending','warning')}</td></tr>`).join('')}</tbody></table>` : CC_UI.empty('bi-people','No participants yet'), null, 'modal-lg');
    });
    if (canManage) {
      el.querySelectorAll('.evt-edit').forEach(b => b.onclick = () => {
        const ev = res.content.find(x => x.id === Number(b.dataset.id));
        CC_UI.openModal('Edit Event', `
          <form id="evt-eform" class="row g-2">
            <div class="col-12"><label class="form-label small">Title *</label><input name="title" class="form-control" value="${esc(ev.title)}" required></div>
            <div class="col-md-6"><label class="form-label small">Category</label><select name="category" class="form-select">${['TECHNICAL','CULTURAL','SPORTS','WORKSHOP','SEMINAR','OTHER'].map(c=>`<option ${ev.category===c?'selected':''}>${c}</option>`).join('')}</select></div>
            <div class="col-md-6"><label class="form-label small">Venue *</label><input name="venue" class="form-control" value="${esc(ev.venue)}" required></div>
            <div class="col-md-6"><label class="form-label small">Event Date & Time *</label><input type="datetime-local" name="eventDate" class="form-control" value="${esc(ev.eventDate.slice(0,16))}" required></div>
            <div class="col-md-6"><label class="form-label small">Max Participants</label><input type="number" name="maxParticipants" class="form-control" value="${ev.maxParticipants||''}"></div>
            <div class="col-12"><label class="form-label small">Description *</label><textarea name="description" rows="3" class="form-control" required>${esc(ev.description)}</textarea></div>
            <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Save Changes</button></div>
          </form>`, (m, close) => {
          m.querySelector('#evt-eform').onsubmit = async (e) => {
            e.preventDefault();
            try { await CC_API.put(`/campus/events/${ev.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Event updated!', 'success'); close(); renderEvents(el, true); }
            catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      });
      el.querySelectorAll('.evt-del').forEach(b => b.onclick = async () => {
        if (!await CC_UI.confirmDialog('Delete Event', 'Remove this event and registrations?')) return;
        try { await CC_API.del(`/campus/events/${b.dataset.id}`); CC_UI.toast('Deleted', 'success'); renderEvents(el, true); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      });
      document.getElementById('evt-checkin').onclick = () => CC_UI.openModal('QR Check-In Desk', `
        <form id="ci-form" class="d-grid gap-2">
          <label class="form-label small">Scan or paste participant QR Token</label>
          <input name="qrCodeToken" class="form-control" required placeholder="CC-EVT-...">
          <button type="submit" class="btn btn-cc-teal mt-2">Verify & Check In</button>
        </form>`, (m, close) => {
        m.querySelector('#ci-form').onsubmit = async (e) => {
          e.preventDefault();
          try {
            const res = await CC_API.post('/campus/events/check-in', Object.fromEntries(new FormData(e.target)));
            CC_UI.toast(`Checked in ${res.attendee}! Cert: ${res.certificateCode}`, 'success'); close();
          } catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
      document.getElementById('evt-new').onclick = () => CC_UI.openModal('Create Event', `
        <form id="evt-form" class="row g-2">
          <div class="col-12"><label class="form-label small">Title *</label><input name="title" class="form-control" required></div>
          <div class="col-md-6"><label class="form-label small">Category</label><select name="category" class="form-select"><option>TECHNICAL</option><option>CULTURAL</option><option>SPORTS</option><option>WORKSHOP</option><option>SEMINAR</option><option>OTHER</option></select></div>
          <div class="col-md-6"><label class="form-label small">Venue *</label><input name="venue" class="form-control" required></div>
          <div class="col-md-6"><label class="form-label small">Event Date & Time *</label><input type="datetime-local" name="eventDate" class="form-control" required></div>
          <div class="col-md-6"><label class="form-label small">Max Participants</label><input type="number" name="maxParticipants" class="form-control" value="100"></div>
          <div class="col-12"><label class="form-label small">Description *</label><textarea name="description" rows="3" class="form-control" required></textarea></div>
          <div class="col-12"><div class="form-check"><input class="form-check-input" type="checkbox" name="teamEvent" value="true" id="tmChk"><label class="form-check-label small" for="tmChk">Team Event</label></div></div>
          <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100">Publish Event</button></div>
        </form>`, (m, close) => {
        m.querySelector('#evt-form').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.post('/campus/events', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Event created!', 'success'); close(); renderEvents(el, true); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    }
  }

  async function renderCampusMap(el, isAdmin = false) {
    CC_UI.loading(el);
    const locs = await CC_API.get('/campus/locations');
    el.innerHTML = `
      <div class="alert alert-info py-2 small d-flex justify-content-between align-items-center">
        <span><i class="bi bi-info-circle me-1"></i>Showing clearly labeled <strong>demonstration campus locations</strong> until institution coordinates are configured.</span>
        ${isAdmin ? `<button id="loc-add" class="btn btn-cc-primary btn-sm">Add Pin</button>` : ''}
      </div>
      <div class="row g-3">
        <div class="col-lg-8"><div class="cc-card p-2"><div id="cc-campus-map"></div></div></div>
        <div class="col-lg-4"><div class="cc-card" style="max-height:460px;overflow-y:auto;">
          <h6 class="fw-bold mb-3">Directory (${locs.length})</h6>
          ${locs.map(l => `<div class="p-2 border-bottom d-flex justify-content-between align-items-start gap-2">
            <div><div class="fw-semibold small">${esc(l.name)}</div><div class="text-muted" style="font-size:.76rem;">${CC_UI.badge(l.category,'teal')} ${esc(l.buildingCode||'')} · ${esc(l.floorInfo||'')}</div></div>
            ${isAdmin ? `<div class="d-flex gap-1"><button class="btn btn-sm btn-outline-primary py-0 px-1 loc-edit" data-id="${l.id}"><i class="bi bi-pencil"></i></button><button class="btn btn-sm btn-outline-danger py-0 px-1 loc-del" data-id="${l.id}"><i class="bi bi-trash"></i></button></div>` : ''}
          </div>`).join('')}
        </div></div>
      </div>`;
    if (window.L && locs.length) {
      const map = L.map('cc-campus-map').setView([locs[0].latitude, locs[0].longitude], 17);
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution: '© OpenStreetMap' }).addTo(map);
      locs.forEach(l => L.marker([l.latitude, l.longitude]).addTo(map)
        .bindPopup(`<strong>${esc(l.name)}</strong><br>${esc(l.category)} · ${esc(l.floorInfo||'')}<br><small>${esc(l.description||'')}</small>`));
    }
    el.querySelectorAll('.loc-edit').forEach(b => b.onclick = () => {
      const loc = locs.find(x => x.id === Number(b.dataset.id));
      CC_UI.openModal('Edit Campus Location', `
        <form id="loc-eform" class="row g-2">
          <div class="col-12"><label class="form-label small">Name *</label><input name="name" class="form-control" value="${esc(loc.name)}" required></div>
          <div class="col-6"><label class="form-label small">Category</label><select name="category" class="form-select">${['BUILDING','CLASSROOM','LAB','LIBRARY','CANTEEN','ADMIN','SPORTS','WASHROOM','DEPARTMENT','AUDITORIUM'].map(c=>`<option ${loc.category===c?'selected':''}>${c}</option>`).join('')}</select></div>
          <div class="col-6"><label class="form-label small">Building Code</label><input name="buildingCode" class="form-control" value="${esc(loc.buildingCode||'')}"></div>
          <div class="col-6"><label class="form-label small">Latitude *</label><input type="number" step="any" name="latitude" class="form-control" value="${loc.latitude}" required></div>
          <div class="col-6"><label class="form-label small">Longitude *</label><input type="number" step="any" name="longitude" class="form-control" value="${loc.longitude}" required></div>
          <div class="col-12"><label class="form-label small">Floor Info</label><input name="floorInfo" class="form-control" value="${esc(loc.floorInfo||'')}"></div>
          <div class="col-12"><label class="form-label small">Description</label><input name="description" class="form-control" value="${esc(loc.description||'')}"></div>
          <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Save Changes</button></div>
        </form>`, (m, close) => {
        m.querySelector('#loc-eform').onsubmit = async (e) => {
          e.preventDefault();
          const body = Object.fromEntries(new FormData(e.target));
          body.latitude = Number(body.latitude); body.longitude = Number(body.longitude); body.demoLocation = false;
          await CC_API.put(`/campus/locations/${loc.id}`, body); CC_UI.toast('Location updated!', 'success'); close(); renderCampusMap(el, true);
        };
      });
    });
    el.querySelectorAll('.loc-del').forEach(b => b.onclick = async () => {
      await CC_API.del(`/campus/locations/${b.dataset.id}`); CC_UI.toast('Removed', 'success'); renderCampusMap(el, isAdmin);
    });
    if (isAdmin) {
      document.getElementById('loc-add').onclick = () => CC_UI.openModal('Add Campus Location', `
        <form id="loc-form" class="row g-2">
          <div class="col-12"><label class="form-label small">Name *</label><input name="name" class="form-control" required></div>
          <div class="col-6"><label class="form-label small">Category</label><select name="category" class="form-select"><option>BUILDING</option><option>CLASSROOM</option><option>LAB</option><option>LIBRARY</option><option>CANTEEN</option><option>ADMIN</option><option>SPORTS</option><option>WASHROOM</option><option>DEPARTMENT</option><option>AUDITORIUM</option></select></div>
          <div class="col-6"><label class="form-label small">Building Code</label><input name="buildingCode" class="form-control"></div>
          <div class="col-6"><label class="form-label small">Latitude *</label><input type="number" step="any" name="latitude" class="form-control" value="19.0765" required></div>
          <div class="col-6"><label class="form-label small">Longitude *</label><input type="number" step="any" name="longitude" class="form-control" value="72.8780" required></div>
          <div class="col-12"><label class="form-label small">Description</label><input name="description" class="form-control"></div>
          <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100">Save Pin</button></div>
        </form>`, (m, close) => {
        m.querySelector('#loc-form').onsubmit = async (e) => {
          e.preventDefault();
          const body = Object.fromEntries(new FormData(e.target));
          body.latitude = Number(body.latitude); body.longitude = Number(body.longitude); body.demoLocation = false;
          await CC_API.post('/campus/locations', body); CC_UI.toast('Location added!', 'success'); close(); renderCampusMap(el, true);
        };
      });
    }
  }

  async function renderClubsSports(el) {
    CC_UI.loading(el);
    const [clubs, teams] = await Promise.all([CC_API.get('/campus/clubs'), CC_API.get('/campus/sports')]);
    el.innerHTML = `
      <h5 class="fw-bold mb-3">College Clubs</h5>
      <div class="row g-3 mb-4">${clubs.map(c => `<div class="col-md-4"><div class="cc-card h-100 d-flex flex-column">
        <div class="d-flex justify-content-between mb-2">${CC_UI.badge(c.category,'info')} <span class="small text-muted">${c.memberCount} members</span></div>
        <h6 class="fw-bold">${esc(c.name)}</h6><p class="small text-muted">${esc(c.description||'')}</p>
        <div class="small text-muted mb-2"><i class="bi bi-calendar me-1"></i>${esc(c.meetingSchedule||'TBA')}</div>
        ${c.announcement ? `<div class="alert alert-light border py-1 px-2 small mb-2">${esc(c.announcement)}</div>` : ''}
        <div class="mt-auto">${c.myStatus ? CC_UI.statusBadge(c.myStatus) : `<button class="btn btn-sm btn-cc-primary club-join" data-id="${c.id}">Request Membership</button>`}</div>
      </div></div>`).join('')}</div>
      <h5 class="fw-bold mb-3">Sports Teams & Leaderboard</h5>
      <div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>#</th><th>Team</th><th>Sport</th><th>Captain</th><th>Played</th><th>Wins</th><th>Points</th><th>Upcoming / Recent</th></tr></thead>
      <tbody>${teams.map((t, i) => `<tr><td class="fw-bold">${i+1}</td><td class="fw-semibold">${esc(t.name)}</td><td>${CC_UI.badge(t.sport,'teal')}</td><td>${esc(t.captainName)}</td><td>${t.matchesPlayed}</td><td>${t.wins}</td><td><strong class="text-primary">${t.points}</strong></td><td class="small">${esc(t.upcomingTournament||'')}<br><span class="text-muted">${esc(t.recentResult||'')}</span></td></tr>`).join('')}</tbody></table></div>`;
    el.querySelectorAll('.club-join').forEach(b => b.onclick = async () => {
      try { await CC_API.post(`/campus/clubs/${b.dataset.id}/join`, { motivation: 'Interested in contributing!' }); CC_UI.toast('Request submitted!', 'success'); renderClubsSports(el); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    });
  }

  async function renderLibrary(el, isAdmin = false) {
    CC_UI.loading(el);
    const [books, issues] = await Promise.all([
      CC_API.get('/campus/books?size=30'),
      CC_API.get(`/campus/books/issues?all=${isAdmin}`)
    ]);
    el.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-3">
        <div class="d-flex gap-2"><input id="bk-q" class="form-control form-control-sm" placeholder="Search title, author, ISBN..." style="width:240px;"><button id="bk-go" class="btn btn-sm btn-outline-primary">Search</button></div>
        ${isAdmin ? `<button id="bk-add" class="btn btn-cc-primary btn-sm"><i class="bi bi-plus-lg me-1"></i>Add Book</button>` : ''}
      </div>
      <div class="cc-table-wrap mb-4"><table class="table cc-table"><thead><tr><th>Title & Author</th><th>ISBN</th><th>Category</th><th>Shelf</th><th>Availability</th><th>Action</th></tr></thead>
      <tbody id="bk-rows">${bookRows(books.content, isAdmin)}</tbody></table></div>
      <div class="cc-table-wrap"><div class="p-3 border-bottom fw-bold">${isAdmin ? 'All Library Reservations & Issues' : 'My Borrowing History'}</div>
        <table class="table cc-table"><thead><tr><th>Book</th><th>Member</th><th>Status</th><th>Issued</th><th>Due</th><th>Action</th></tr></thead>
        <tbody>${issues.length ? issues.map(i => `<tr><td class="fw-semibold">${esc(i.bookTitle)}</td><td>${esc(i.userName)}</td><td>${CC_UI.statusBadge(i.status)}</td><td class="small">${esc(i.issuedDate||'-')}</td><td class="small">${esc(i.dueDate||'-')}</td>
          <td>${isAdmin && i.status==='RESERVED' ? `<button class="btn btn-sm btn-outline-primary py-0 bi-upd" data-id="${i.id}" data-st="ISSUED">Issue</button>` : ''}
              ${isAdmin && i.status==='ISSUED' ? `<button class="btn btn-sm btn-outline-success py-0 bi-upd" data-id="${i.id}" data-st="RETURNED">Return</button>` : ''}</td></tr>`).join('') : `<tr><td colspan="6">${CC_UI.empty('bi-book','No borrowing records')}</td></tr>`}</tbody></table></div>`;

    const bindRes = () => el.querySelectorAll('.bk-res').forEach(b => b.onclick = async () => {
      try { await CC_API.post(`/campus/books/${b.dataset.id}/reserve`, {}); CC_UI.toast('Book reserved!', 'success'); renderLibrary(el, isAdmin); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    });
    bindRes();
    el.querySelectorAll('.bi-upd').forEach(b => b.onclick = async () => {
      await CC_API.patch(`/campus/books/issues/${b.dataset.id}`, { status: b.dataset.st });
      CC_UI.toast('Updated!', 'success'); renderLibrary(el, isAdmin);
    });
    document.getElementById('bk-go').onclick = async () => {
      const d = await CC_API.get(`/campus/books?q=${encodeURIComponent(document.getElementById('bk-q').value)}`);
      document.getElementById('bk-rows').innerHTML = bookRows(d.content, isAdmin); bindRes();
    };
    if (isAdmin) {
      el.querySelectorAll('.bk-edit').forEach(b => b.onclick = () => {
        const bk = books.content.find(x => x.id === Number(b.dataset.id));
        CC_UI.openModal('Edit Book', `
          <form id="bk-eform" class="row g-2">
            <div class="col-md-6"><label class="form-label small">ISBN *</label><input name="isbn" class="form-control" value="${esc(bk.isbn)}" required></div>
            <div class="col-md-6"><label class="form-label small">Category *</label><input name="category" class="form-control" value="${esc(bk.category)}" required></div>
            <div class="col-12"><label class="form-label small">Title *</label><input name="title" class="form-control" value="${esc(bk.title)}" required></div>
            <div class="col-md-6"><label class="form-label small">Author *</label><input name="author" class="form-control" value="${esc(bk.author)}" required></div>
            <div class="col-md-3"><label class="form-label small">Shelf</label><input name="shelfLocation" class="form-control" value="${esc(bk.shelfLocation||'')}"></div>
            <div class="col-md-3"><label class="form-label small">Copies</label><input type="number" name="totalCopies" class="form-control" value="${bk.totalCopies}"></div>
            <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Save Changes</button></div>
          </form>`, (m, close) => {
          m.querySelector('#bk-eform').onsubmit = async (e) => {
            e.preventDefault();
            const bd = Object.fromEntries(new FormData(e.target)); bd.totalCopies = Number(bd.totalCopies); bd.availableCopies = bk.availableCopies;
            try { await CC_API.put(`/campus/books/${bk.id}`, bd); CC_UI.toast('Book updated!', 'success'); close(); renderLibrary(el, true); }
            catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      });
      el.querySelectorAll('.bk-del').forEach(b => b.onclick = async () => {
        if (!await CC_UI.confirmDialog('Delete Book', 'Delete this book from catalog?')) return;
        await CC_API.del(`/campus/books/${b.dataset.id}`); CC_UI.toast('Deleted', 'success'); renderLibrary(el, true);
      });
      document.getElementById('bk-add').onclick = () => CC_UI.openModal('Add Book to Catalog', `
        <form id="bk-form" class="row g-2">
          <div class="col-md-6"><label class="form-label small">ISBN *</label><input name="isbn" class="form-control" required></div>
          <div class="col-md-6"><label class="form-label small">Category *</label><input name="category" class="form-control" required></div>
          <div class="col-12"><label class="form-label small">Title *</label><input name="title" class="form-control" required></div>
          <div class="col-md-6"><label class="form-label small">Author *</label><input name="author" class="form-control" required></div>
          <div class="col-md-3"><label class="form-label small">Shelf</label><input name="shelfLocation" class="form-control" value="A-01"></div>
          <div class="col-md-3"><label class="form-label small">Copies</label><input type="number" name="totalCopies" class="form-control" value="3"></div>
          <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Add Book</button></div>
        </form>`, (m, close) => {
        m.querySelector('#bk-form').onsubmit = async (e) => {
          e.preventDefault();
          const b = Object.fromEntries(new FormData(e.target)); b.totalCopies = Number(b.totalCopies); b.availableCopies = b.totalCopies;
          try { await CC_API.post('/campus/books', b); CC_UI.toast('Book added!', 'success'); close(); renderLibrary(el, true); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    }
  }

  function bookRows(list, isAdmin = false) {
    if (!list.length) return `<tr><td colspan="6">${CC_UI.empty('bi-search','No matching books')}</td></tr>`;
    return list.map(b => `<tr><td><div class="fw-semibold">${esc(b.title)}</div><div class="small text-muted">${esc(b.author)}</div></td>
      <td class="small">${esc(b.isbn)}</td><td>${CC_UI.badge(b.category,'info')}</td><td class="small">${esc(b.shelfLocation||'-')}</td>
      <td>${b.availableCopies > 0 ? CC_UI.badge(`${b.availableCopies}/${b.totalCopies} Available`,'success') : CC_UI.badge('Out of Stock','danger')}</td>
      <td class="text-nowrap">${b.availableCopies > 0 ? `<button class="btn btn-sm btn-cc-primary py-0 bk-res" data-id="${b.id}">Reserve</button>` : '-'}
      ${isAdmin ? ` <button class="btn btn-sm btn-outline-secondary py-0 bk-edit" data-id="${b.id}"><i class="bi bi-pencil"></i></button> <button class="btn btn-sm btn-outline-danger py-0 bk-del" data-id="${b.id}"><i class="bi bi-trash"></i></button>` : ''}</td></tr>`).join('');
  }

  async function renderPlacements(el, role = 'STUDENT') {
    CC_UI.loading(el);
    const isAdmin = role === 'ADMIN';
    const opps = await CC_API.get('/campus/placements?size=30');
    const apps = role === 'STUDENT' ? await CC_API.get('/campus/placements/my-applications') : [];
    el.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h5 class="fw-bold mb-0">Placements & Internships</h5>
        ${isAdmin ? `<button id="pl-new" class="btn btn-cc-primary btn-sm"><i class="bi bi-plus-lg me-1"></i>Post Opportunity</button>` : ''}
      </div>
      <div class="row g-3 mb-4">${opps.content.map(o => `<div class="col-md-6"><div class="cc-card h-100 d-flex flex-column">
        <div class="d-flex justify-content-between mb-2">${CC_UI.badge(o.opportunityType,'teal')} <span class="small text-muted">Deadline: ${esc(o.applicationDeadline)}</span></div>
        <h6 class="fw-bold">${esc(o.roleTitle)}</h6>
        <div class="text-primary fw-semibold small mb-1">${esc(o.companyName)} · ${esc(o.location||'')} · ${esc(o.compensation||'')}</div>
        <p class="small text-muted flex-grow-1">${esc(o.description)}</p>
        <div class="small text-muted mb-2"><strong>Eligibility:</strong> ${esc(o.eligibilityCriteria||'Open')}</div>
        ${o.prepResources ? `<div class="alert alert-light border py-1 px-2 small mb-2"><strong>Prep:</strong> ${esc(o.prepResources)}</div>` : ''}
        <div class="mt-auto d-flex gap-2">
          ${role==='STUDENT' ? (o.applied ? CC_UI.badge('Applied','success') : `<button class="btn btn-sm btn-cc-primary pl-apply" data-id="${o.id}" data-title="${esc(o.companyName+' - '+o.roleTitle)}">Apply Now</button>`) : ''}
          ${isAdmin ? `<button class="btn btn-sm btn-outline-primary pl-apps" data-id="${o.id}" data-title="${esc(o.companyName)}">Applicants (${o.applicationCount})</button>
            <button class="btn btn-sm btn-outline-secondary pl-edit" data-id="${o.id}"><i class="bi bi-pencil"></i> Edit</button>
            <button class="btn btn-sm btn-outline-danger pl-del" data-id="${o.id}"><i class="bi bi-trash"></i></button>` : ''}
        </div>
      </div></div>`).join('')}</div>
      ${role==='STUDENT' ? `<div class="cc-table-wrap"><div class="p-3 border-bottom fw-bold">My Applications</div>
        <table class="table cc-table"><thead><tr><th>Company</th><th>Role</th><th>Resume</th><th>Status</th></tr></thead>
        <tbody>${apps.length ? apps.map(a=>`<tr><td class="fw-semibold">${esc(a.companyName)}</td><td>${esc(a.roleTitle)}</td><td class="small">${esc(a.resumeName||'-')}</td><td>${CC_UI.statusBadge(a.status)}</td></tr>`).join('') : `<tr><td colspan="4">${CC_UI.empty('bi-briefcase','No applications yet')}</td></tr>`}</tbody></table></div>` : ''}`;

    el.querySelectorAll('.pl-apply').forEach(b => b.onclick = () => CC_UI.openModal('Apply: ' + b.dataset.title, `
      <form id="ap-form" class="d-grid gap-3">
        <div><label class="form-label small">Cover Note</label><textarea name="coverNote" rows="3" class="form-control"></textarea></div>
        <div><label class="form-label small">Upload Resume (PDF/DOCX)</label><input type="file" name="resume" class="form-control" accept=".pdf,.doc,.docx"></div>
        <button type="submit" class="btn btn-cc-primary">Submit Application</button>
      </form>`, (m, close) => {
      m.querySelector('#ap-form').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.upload(`/campus/placements/${b.dataset.id}/apply`, new FormData(e.target)); CC_UI.toast('Applied!', 'success'); close(); renderPlacements(el, role); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    }));
    el.querySelectorAll('.pl-apps').forEach(b => b.onclick = async () => {
      const list = await CC_API.get(`/campus/placements/${b.dataset.id}/applications`);
      CC_UI.openModal('Applicants: ' + b.dataset.title, list.length ? `<table class="table table-sm"><thead><tr><th>Student</th><th>CGPA</th><th>Status</th><th>Update</th></tr></thead>
        <tbody>${list.map(a=>`<tr><td>${esc(a.studentName)}<br><small class="text-muted">${esc(a.rollNumber)}</small></td><td>${a.cgpa}</td><td>${CC_UI.statusBadge(a.status)}</td>
          <td><select class="form-select form-select-sm ap-st" data-id="${a.id}">${['APPLIED','SHORTLISTED','INTERVIEW','SELECTED','REJECTED'].map(s=>`<option ${s===a.status?'selected':''}>${s}</option>`).join('')}</select></td></tr>`).join('')}</tbody></table>` : CC_UI.empty('bi-people','No applicants yet'), (m) => {
        m.querySelectorAll('.ap-st').forEach(sel => sel.onchange = async () => {
          await CC_API.patch(`/campus/placements/applications/${sel.dataset.id}/status`, { status: sel.value });
          CC_UI.toast('Status updated & student notified', 'success');
        });
      }, 'modal-lg');
    });
    if (isAdmin) {
      el.querySelectorAll('.pl-edit').forEach(b => b.onclick = () => {
        const o = opps.content.find(x => x.id === Number(b.dataset.id));
        CC_UI.openModal('Edit Placement Opportunity', `
          <form id="pl-eform" class="row g-2">
            <div class="col-6"><label class="form-label small">Company *</label><input name="companyName" class="form-control" value="${esc(o.companyName)}" required></div>
            <div class="col-6"><label class="form-label small">Role *</label><input name="roleTitle" class="form-control" value="${esc(o.roleTitle)}" required></div>
            <div class="col-4"><label class="form-label small">Type</label><select name="opportunityType" class="form-select">${['INTERNSHIP','FULL_TIME','PART_TIME','APPRENTICESHIP'].map(t=>`<option ${o.opportunityType===t?'selected':''}>${t}</option>`).join('')}</select></div>
            <div class="col-4"><label class="form-label small">Package / Stipend</label><input name="compensation" class="form-control" value="${esc(o.compensation||'')}"></div>
            <div class="col-4"><label class="form-label small">Deadline *</label><input type="date" name="applicationDeadline" class="form-control" value="${esc(o.applicationDeadline)}" required></div>
            <div class="col-12"><label class="form-label small">Location</label><input name="location" class="form-control" value="${esc(o.location||'')}"></div>
            <div class="col-12"><label class="form-label small">Eligibility Criteria</label><input name="eligibilityCriteria" class="form-control" value="${esc(o.eligibilityCriteria||'')}"></div>
            <div class="col-12"><label class="form-label small">Description *</label><textarea name="description" rows="3" class="form-control" required>${esc(o.description)}</textarea></div>
            <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Save Changes</button></div>
          </form>`, (m, close) => {
          m.querySelector('#pl-eform').onsubmit = async (e) => {
            e.preventDefault();
            try { await CC_API.put(`/campus/placements/${o.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Updated!', 'success'); close(); renderPlacements(el, role); }
            catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      });
      el.querySelectorAll('.pl-del').forEach(b => b.onclick = async () => {
        if (!await CC_UI.confirmDialog('Delete Opportunity', 'Delete this placement drive?')) return;
        await CC_API.del(`/campus/placements/${b.dataset.id}`); CC_UI.toast('Deleted', 'success'); renderPlacements(el, role);
      });
      document.getElementById('pl-new').onclick = () => CC_UI.openModal('Post Placement Opportunity', `
        <form id="pl-form" class="row g-2">
          <div class="col-6"><label class="form-label small">Company *</label><input name="companyName" class="form-control" required></div>
          <div class="col-6"><label class="form-label small">Role *</label><input name="roleTitle" class="form-control" required></div>
          <div class="col-4"><label class="form-label small">Type</label><select name="opportunityType" class="form-select"><option>INTERNSHIP</option><option>FULL_TIME</option><option>PART_TIME</option></select></div>
          <div class="col-4"><label class="form-label small">Package / Stipend</label><input name="compensation" class="form-control"></div>
          <div class="col-4"><label class="form-label small">Deadline *</label><input type="date" name="applicationDeadline" class="form-control" required></div>
          <div class="col-12"><label class="form-label small">Location & Eligibility</label><input name="eligibilityCriteria" class="form-control"></div>
          <div class="col-12"><label class="form-label small">Description *</label><textarea name="description" rows="3" class="form-control" required></textarea></div>
          <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Publish</button></div>
        </form>`, (m, close) => {
        m.querySelector('#pl-form').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.post('/campus/placements', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Posted!', 'success'); close(); renderPlacements(el, role); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    }
  }

  return { renderAnnouncements, renderEvents, renderCampusMap, renderClubsSports, renderLibrary, renderPlacements };
})();
