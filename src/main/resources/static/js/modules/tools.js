/**
 * Reusable Tool Modules: AI Assistant (honest config status), Messaging,
 * Notifications, Profile, Settings, Help & Support / Complaints.
 */
const CC_TOOLS = (() => {
  const esc = CC_UI.esc;

  async function renderAiAssistant(el) {
    CC_UI.loading(el);
    const status = await CC_API.get('/tools/ai/status');
    el.innerHTML = `
      <div class="cc-card" style="max-width:860px;">
        <div class="d-flex justify-content-between align-items-center mb-3">
          <div><h5 class="fw-bold mb-0"><i class="bi bi-robot text-primary me-2"></i>CampusConnect AI Assistant</h5>
            <div class="small text-muted">College FAQs, concept explanations, study summaries & practice questions</div></div>
          ${status.configured ? CC_UI.badge('Connected','success') : CC_UI.badge('API Key Not Configured','warning')}
        </div>
        ${!status.configured ? `<div class="alert alert-warning small">
          <strong>Configuration Required:</strong> ${esc(status.message)}<br>
          <span class="text-muted">Example env vars: <code>AI_API_KEY</code>, <code>AI_API_URL</code> (optional), <code>AI_MODEL</code> (optional).</span>
        </div>` : ''}
        <div id="ai-box" class="cc-chat-box mb-3">
          <div class="cc-bubble theirs">${status.configured ? 'Hi! Ask me anything about your subjects, exam prep, or college FAQs.' : 'AI provider credentials are not yet configured on this server. Once an administrator sets AI_API_KEY, live responses will appear here.'}</div>
        </div>
        <form id="ai-form" class="d-flex gap-2">
          <select id="ai-mode" class="form-select" style="max-width:170px;">
            <option value="faq">Campus FAQ</option><option value="explain">Explain Concept</option>
            <option value="summary">Summarize Notes</option><option value="quiz">Practice Questions</option>
          </select>
          <input id="ai-input" class="form-control" placeholder="Ask a question..." required>
          <button class="btn btn-cc-primary px-4">Send</button>
        </form>
      </div>`;
    document.getElementById('ai-form').onsubmit = async (e) => {
      e.preventDefault();
      const input = document.getElementById('ai-input');
      const box = document.getElementById('ai-box');
      const q = input.value.trim(); if (!q) return;
      box.innerHTML += `<div class="cc-bubble mine">${esc(q)}</div>`;
      input.value = '';
      try {
        const res = await CC_API.post('/tools/ai/chat', { prompt: q, mode: document.getElementById('ai-mode').value });
        box.innerHTML += `<div class="cc-bubble theirs">${esc(res.reply || res.message)}</div>`;
      } catch (err) {
        box.innerHTML += `<div class="cc-bubble theirs text-danger">${esc(err.message)}</div>`;
      }
      box.scrollTop = box.scrollHeight;
    };
  }

  async function renderMessages(el) {
    CC_UI.loading(el);
    const [convs, users] = await Promise.all([CC_API.get('/tools/conversations'), CC_API.get('/profile/directory')]);
    const me = CC_API.getUser();
    el.innerHTML = `
      <div class="row g-3">
        <div class="col-lg-4"><div class="cc-card h-100">
          <div class="d-flex justify-content-between align-items-center mb-3"><h6 class="fw-bold mb-0">Conversations</h6>
            <button id="msg-new" class="btn btn-sm btn-cc-primary py-0 px-2">+ New</button></div>
          <div class="d-grid gap-1">${convs.length ? convs.map(c => `
            <button class="btn btn-light border text-start conv-item" data-id="${c.id}" data-name="${esc(c.otherUserName)}">
              <div class="d-flex justify-content-between"><strong class="small">${esc(c.otherUserName)}</strong>
                ${c.unreadCount ? CC_UI.badge(c.unreadCount,'danger') : ''}</div>
              <div class="text-muted" style="font-size:.75rem;">${esc(c.otherUserRole)} · ${esc(c.subject||'Chat')}</div>
            </button>`).join('') : '<div class="small text-muted">No conversations yet.</div>'}</div>
        </div></div>
        <div class="col-lg-8"><div class="cc-card h-100 d-flex flex-column" id="msg-pane">${CC_UI.empty('bi-chat-left-text','Select a conversation','Or start a new chat with a classmate or faculty member')}</div></div>
      </div>`;

    const openConv = async (cid, name) => {
      const pane = document.getElementById('msg-pane');
      const msgs = await CC_API.get(`/tools/conversations/${cid}/messages`);
      pane.innerHTML = `
        <h6 class="fw-bold border-bottom pb-2 mb-3"><i class="bi bi-person-circle me-2 text-primary"></i>${esc(name)}</h6>
        <div id="chat-scroll" class="cc-chat-box flex-grow-1 mb-3">${msgs.map(m => `
          <div class="cc-bubble ${m.senderId===me.id?'mine':'theirs'}">
            <div>${esc(m.content)}</div>
            ${m.hasAttachment ? `<a href="/api/v1/tools/messages/${m.id}/attachment" class="small d-block mt-1 ${m.senderId===me.id?'text-white':'text-primary'}"><i class="bi bi-paperclip"></i> ${esc(m.attachmentOriginalName)}</a>` : ''}
            <div style="font-size:.68rem;opacity:.7;margin-top:3px;">${CC_UI.fmtDateTime(m.createdAt)}</div>
          </div>`).join('')}</div>
        <form id="send-msg" class="d-flex gap-2 align-items-center">
          <input name="content" class="form-control form-control-sm" placeholder="Type a message..." required>
          <input type="file" name="file" class="form-control form-control-sm" style="max-width:170px;">
          <button class="btn btn-cc-primary btn-sm px-3">Send</button>
        </form>`;
      const sc = document.getElementById('chat-scroll'); sc.scrollTop = sc.scrollHeight;
      document.getElementById('send-msg').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.upload(`/tools/conversations/${cid}/messages`, new FormData(e.target)); openConv(cid, name); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    };

    el.querySelectorAll('.conv-item').forEach(b => b.onclick = () => openConv(b.dataset.id, b.dataset.name));
    if (convs.length) openConv(convs[0].id, convs[0].otherUserName);

    document.getElementById('msg-new').onclick = () => CC_UI.openModal('New Message', `
      <form id="nc-form" class="d-grid gap-2">
        <div><label class="form-label small">Recipient</label><select name="recipientId" class="form-select">${users.map(u=>`<option value="${u.id}">${esc(u.fullName)} (${esc(u.role)})</option>`).join('')}</select></div>
        <div><label class="form-label small">Subject</label><input name="subject" class="form-control" value="Campus Query"></div>
        <button type="submit" class="btn btn-cc-primary mt-2">Start Chat</button>
      </form>`, (m, close) => {
      m.querySelector('#nc-form').onsubmit = async (e) => {
        e.preventDefault();
        try {
          const fd = Object.fromEntries(new FormData(e.target));
          await CC_API.post('/tools/conversations', fd); close(); renderMessages(el);
        } catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
  }

  async function renderNotifications(el) {
    CC_UI.loading(el);
    const res = await CC_API.get('/tools/notifications');
    el.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h5 class="fw-bold mb-0">Notifications (${res.unreadCount} unread)</h5>
        <button id="n-all" class="btn btn-sm btn-outline-primary">Mark All Read</button>
      </div>
      <div class="d-grid gap-2">${res.items.length ? res.items.map(n => `
        <div class="cc-card py-3 d-flex justify-content-between align-items-start gap-3 ${n.read?'opacity-75':''}">
          <div><div class="d-flex gap-2 align-items-center mb-1">${CC_UI.badge(n.type,'info')} <strong class="small">${esc(n.title)}</strong> ${!n.read?CC_UI.badge('NEW','warning'):''}</div>
            <div class="small text-muted">${esc(n.message)}</div><div class="text-muted" style="font-size:.72rem;">${CC_UI.fmtDateTime(n.createdAt)}</div></div>
          ${!n.read ? `<button class="btn btn-sm btn-outline-success py-0 n-read" data-id="${n.id}">Read</button>` : ''}
        </div>`).join('') : CC_UI.empty('bi-bell','All caught up!')}</div>`;
    document.getElementById('n-all').onclick = async () => { await CC_API.post('/tools/notifications/read-all', {}); renderNotifications(el); };
    el.querySelectorAll('.n-read').forEach(b => b.onclick = async () => { await CC_API.patch(`/tools/notifications/${b.dataset.id}/read`, {}); renderNotifications(el); });
  }

  async function renderProfile(el) {
    CC_UI.loading(el);
    const p = await CC_API.get('/profile');
    const st = p.student; const fc = p.faculty;
    el.innerHTML = `
      <div class="row g-4"><div class="col-lg-4"><div class="cc-card text-center">
        <div class="rounded-circle bg-primary bg-opacity-10 text-primary d-inline-flex align-items-center justify-content-center mb-3" style="width:84px;height:84px;font-size:2rem;font-weight:800;">${esc((p.fullName||'U')[0])}</div>
        <h5 class="fw-bold mb-1">${esc(p.fullName)}</h5>
        <div class="mb-2">${CC_UI.badge(p.role,'teal')}</div>
        <div class="small text-muted">${esc(p.email)}</div>
        ${st ? `<hr><div class="small text-start d-grid gap-1"><div><strong>Roll No:</strong> ${esc(st.rollNumber)}</div><div><strong>Department:</strong> ${esc(st.departmentName||'-')}</div><div><strong>Class:</strong> ${esc(st.className||'-')}</div><div><strong>CGPA:</strong> ${esc(st.cgpa)}</div></div>` : ''}
        ${fc ? `<hr><div class="small text-start d-grid gap-1"><div><strong>Employee ID:</strong> ${esc(fc.employeeId)}</div><div><strong>Designation:</strong> ${esc(fc.designation||'-')}</div><div><strong>Department:</strong> ${esc(fc.departmentName||'-')}</div><div><strong>Office:</strong> ${esc(fc.officeRoom||'-')}</div></div>` : ''}
      </div></div>
      <div class="col-lg-8"><div class="cc-card"><h6 class="fw-bold mb-3">Edit Profile</h6>
        <form id="prof-form" class="row g-3">
          <div class="col-md-6"><label class="form-label small">Full Name</label><input name="fullName" class="form-control" value="${esc(p.fullName)}"></div>
          <div class="col-md-6"><label class="form-label small">Phone</label><input name="phone" class="form-control" value="${esc(p.phone||'')}"></div>
          <div class="col-12"><label class="form-label small">Bio</label><textarea name="bio" rows="2" class="form-control">${esc(p.bio||'')}</textarea></div>
          ${st ? `<div class="col-12"><label class="form-label small">Skills</label><input name="skills" class="form-control" value="${esc(st.skills||'')}"></div>
            <div class="col-md-6"><label class="form-label small">Guardian Name</label><input name="guardianName" class="form-control" value="${esc(st.guardianName||'')}"></div>
            <div class="col-md-6"><label class="form-label small">Guardian Phone</label><input name="guardianPhone" class="form-control" value="${esc(st.guardianPhone||'')}"></div>` : ''}
          ${fc ? `<div class="col-md-6"><label class="form-label small">Office Room</label><input name="officeRoom" class="form-control" value="${esc(fc.officeRoom||'')}"></div>
            <div class="col-md-6"><label class="form-label small">Office Hours</label><input name="officeHours" class="form-control" value="${esc(fc.officeHours||'')}"></div>` : ''}
          <div class="col-12"><button type="submit" class="btn btn-cc-primary">Save Changes</button></div>
        </form></div></div></div>`;
    document.getElementById('prof-form').onsubmit = async (e) => {
      e.preventDefault();
      try { await CC_API.put('/profile', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Profile updated!', 'success'); renderProfile(el); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    };
  }

  function renderSettings(el) {
    el.innerHTML = `<div class="cc-card" style="max-width:560px;">
      <h5 class="fw-bold mb-3">Account Security & Settings</h5>
      <form id="pw-form" class="d-grid gap-3">
        <div><label class="form-label small fw-semibold">Current Password</label><input type="password" name="currentPassword" class="form-control" required></div>
        <div><label class="form-label small fw-semibold">New Password (min 8 chars)</label><input type="password" name="newPassword" minlength="8" class="form-control" required></div>
        <button type="submit" class="btn btn-cc-primary">Change Password</button>
      </form></div>`;
    document.getElementById('pw-form').onsubmit = async (e) => {
      e.preventDefault();
      try { await CC_API.post('/auth/change-password', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Password changed!', 'success'); e.target.reset(); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    };
  }

  async function renderComplaints(el, isAdmin = false) {
    CC_UI.loading(el);
    const list = await CC_API.get(`/tools/complaints?all=${isAdmin}`);
    el.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h5 class="fw-bold mb-0">${isAdmin ? 'Complaint & Support Management' : 'Help & Support Tickets'}</h5>
        ${!isAdmin ? `<button id="cmp-new" class="btn btn-cc-primary btn-sm">+ Submit Ticket</button>` : ''}
      </div>
      <div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>Subject</th><th>Category</th><th>Priority</th><th>Status</th><th>Response / Action</th></tr></thead>
      <tbody>${list.length ? list.map(c => `<tr><td><div class="fw-semibold">${esc(c.subject)}</div><div class="small text-muted">${esc(c.userName)} — ${esc(c.description)}</div></td>
        <td>${CC_UI.badge(c.category,'info')}</td><td>${CC_UI.statusBadge(c.priority)}</td><td>${CC_UI.statusBadge(c.status)}</td>
        <td class="small">${esc(c.adminResponse||'Awaiting review')} ${isAdmin ? `<br><button class="btn btn-sm btn-outline-primary py-0 mt-1 cmp-res" data-id="${c.id}">Respond</button>` : ''}</td></tr>`).join('') : `<tr><td colspan="5">${CC_UI.empty('bi-life-preserver','No support tickets')}</td></tr>`}</tbody></table></div>`;
    if (!isAdmin) {
      document.getElementById('cmp-new').onclick = () => CC_UI.openModal('Submit Support Ticket', `
        <form id="cmp-form" class="d-grid gap-2">
          <div><label class="form-label small">Category</label><select name="category" class="form-select"><option>TECHNICAL</option><option>ACADEMIC</option><option>INFRASTRUCTURE</option><option>HOSTEL</option><option>OTHER</option></select></div>
          <div><label class="form-label small">Priority</label><select name="priority" class="form-select"><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>URGENT</option></select></div>
          <div><label class="form-label small">Subject *</label><input name="subject" class="form-control" required></div>
          <div><label class="form-label small">Description *</label><textarea name="description" rows="3" class="form-control" required></textarea></div>
          <button type="submit" class="btn btn-cc-primary mt-2">Submit</button>
        </form>`, (m, close) => {
        m.querySelector('#cmp-form').onsubmit = async (e) => {
          e.preventDefault();
          await CC_API.post('/tools/complaints', Object.fromEntries(new FormData(e.target)));
          CC_UI.toast('Ticket submitted!', 'success'); close(); renderComplaints(el, false);
        };
      });
    } else {
      el.querySelectorAll('.cmp-res').forEach(b => b.onclick = () => {
        const st = prompt('Status (OPEN / IN_PROGRESS / RESOLVED / REJECTED):', 'RESOLVED'); if (!st) return;
        const adminResponse = prompt('Response note:') || '';
        CC_API.patch(`/tools/complaints/${b.dataset.id}`, { status: st, adminResponse })
          .then(() => { CC_UI.toast('Ticket updated', 'success'); renderComplaints(el, true); })
          .catch(err => CC_UI.toast(err.message, 'error'));
      });
    }
  }

  return { renderAiAssistant, renderMessages, renderNotifications, renderProfile, renderSettings, renderComplaints };
})();
