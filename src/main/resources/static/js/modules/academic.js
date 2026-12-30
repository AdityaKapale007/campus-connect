/**
 * Reusable Academic Modules: Attendance (+Calculator +Marking), Timetable,
 * Study Materials, Assignments (+Submissions +Grading), Examinations.
 */
const CC_ACADEMIC = (() => {
  const esc = CC_UI.esc;

  async function renderStudentAttendance(el) {
    CC_UI.loading(el);
    const data = await CC_API.get('/academic/attendance/me');
    const shortageAlert = data.shortageCount > 0
      ? `<div class="alert alert-warning d-flex align-items-center gap-2 small"><i class="bi bi-exclamation-triangle-fill fs-5"></i>
           <div><strong>Attendance Alert:</strong> You are below the minimum requirement in <strong>${data.shortageCount}</strong> subject(s). Use the calculator below to plan ahead.</div></div>`
      : '';

    const rows = (data.subjects || []).map(s => `
      <tr>
        <td><div class="fw-semibold">${esc(s.subjectCode)} — ${esc(s.subjectName)}</div><div class="small text-muted">${esc(s.facultyName)}</div></td>
        <td>${s.totalLectures}</td><td>${s.attendedLectures}</td><td>${s.missedLectures}</td>
        <td>
          <div class="d-flex align-items-center gap-2">
            <div class="progress flex-grow-1" style="height:8px;min-width:80px;">
              <div class="progress-bar ${s.shortage ? 'bg-danger' : 'bg-success'}" style="width:${Math.min(100, s.percentage)}%"></div>
            </div>
            <span class="fw-bold small ${s.shortage ? 'text-danger' : 'text-success'}">${s.percentage}%</span>
          </div>
        </td>
        <td>${s.shortage ? CC_UI.badge(`Attend next ${s.classesNeeded}`, 'danger') : CC_UI.badge(`Can miss ${s.classesCanMiss}`, 'success')}</td>
      </tr>`).join('');

    el.innerHTML = `
      ${shortageAlert}
      <div class="row g-3 mb-4">
        <div class="col-md-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-primary bg-opacity-10 text-primary"><i class="bi bi-pie-chart-fill"></i></div><div><div class="cc-kpi-val">${data.overallPercentage}%</div><div class="cc-kpi-lbl">Overall Attendance</div></div></div></div>
        <div class="col-md-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-success bg-opacity-10 text-success"><i class="bi bi-check2-circle"></i></div><div><div class="cc-kpi-val">${data.attendedLectures}</div><div class="cc-kpi-lbl">Attended Lectures</div></div></div></div>
        <div class="col-md-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-danger bg-opacity-10 text-danger"><i class="bi bi-x-circle"></i></div><div><div class="cc-kpi-val">${data.missedLectures}</div><div class="cc-kpi-lbl">Missed Lectures</div></div></div></div>
        <div class="col-md-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-warning bg-opacity-10 text-warning"><i class="bi bi-flag"></i></div><div><div class="cc-kpi-val">${data.minRequired}%</div><div class="cc-kpi-lbl">Min Required</div></div></div></div>
      </div>

      <div class="row g-4 mb-4">
        <div class="col-lg-7">
          <div class="cc-card h-100"><h6 class="fw-bold mb-3">Subject-Wise Attendance Chart</h6><canvas id="cc-att-sub-chart" height="140"></canvas></div>
        </div>
        <div class="col-lg-5">
          <div class="cc-card h-100">
            <h6 class="fw-bold mb-2"><i class="bi bi-calculator text-primary me-2"></i>Attendance Target Calculator</h6>
            <p class="small text-muted">Check how many upcoming lectures you must attend (or can miss).</p>
            <form id="cc-att-calc" class="row g-2">
              <div class="col-4"><label class="form-label small mb-1">Attended</label><input type="number" name="attended" min="0" value="${data.attendedLectures}" class="form-control form-control-sm" required></div>
              <div class="col-4"><label class="form-label small mb-1">Total</label><input type="number" name="total" min="1" value="${Math.max(1, data.totalLectures)}" class="form-control form-control-sm" required></div>
              <div class="col-4"><label class="form-label small mb-1">Target %</label><input type="number" name="target" min="1" max="99" value="${data.minRequired}" class="form-control form-control-sm" required></div>
              <div class="col-12 mt-2"><button type="submit" class="btn btn-cc-primary btn-sm w-100">Calculate Plan</button></div>
            </form>
            <div id="cc-calc-out" class="mt-3 small"></div>
          </div>
        </div>
      </div>

      <div class="cc-table-wrap">
        <div class="p-3 border-bottom fw-bold">Subject-Wise Attendance Breakdown</div>
        <table class="table cc-table"><thead><tr><th>Subject</th><th>Total</th><th>Attended</th><th>Missed</th><th>Percentage</th><th>Status</th></tr></thead>
        <tbody>${rows || '<tr><td colspan="6">' + CC_UI.empty('bi-calendar-x', 'No enrolled subjects yet') + '</td></tr>'}</tbody></table>
      </div>`;

    document.getElementById('cc-att-calc').addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try {
        const res = await CC_API.get(`/academic/attendance/calculator?attended=${fd.get('attended')}&total=${fd.get('total')}&target=${fd.get('target')}`);
        const out = document.getElementById('cc-calc-out');
        if (res.belowTarget) {
          out.innerHTML = `<div class="alert alert-danger py-2 mb-0">Current: <strong>${res.currentPercentage}%</strong>. Attend the next <strong>${res.classesNeeded}</strong> consecutive class(es) to reach <strong>${res.targetPercentage}%</strong>.</div>`;
        } else {
          out.innerHTML = `<div class="alert alert-success py-2 mb-0">Current: <strong>${res.currentPercentage}%</strong>. You can safely miss <strong>${res.classesCanMiss}</strong> class(es) and stay ≥ <strong>${res.targetPercentage}%</strong>.</div>`;
        }
      } catch (err) { CC_UI.toast(err.message, 'error'); }
    });

    if (window.Chart && data.subjects && data.subjects.length) {
      new Chart(document.getElementById('cc-att-sub-chart'), {
        type: 'bar',
        data: {
          labels: data.subjects.map(s => s.subjectCode),
          datasets: [{ label: 'Attendance %', data: data.subjects.map(s => s.percentage),
            backgroundColor: data.subjects.map(s => s.shortage ? '#DC2626' : '#1D4ED8'), borderRadius: 6 }]
        },
        options: { scales: { y: { beginAtZero: true, max: 100 } }, plugins: { legend: { display: false } } }
      });
    }
  }

  async function renderFacultyAttendance(el, isAdmin = false) {
    CC_UI.loading(el);
    const subjects = await CC_API.get('/academic/subjects');
    if (!subjects.length) { el.innerHTML = CC_UI.empty('bi-journal-x', 'No subjects assigned yet'); return; }
    const today = new Date().toISOString().slice(0, 10);

    el.innerHTML = `
      <div class="cc-card mb-4">
        <h6 class="fw-bold mb-3">${isAdmin ? 'Manage / Mark Subject Attendance' : 'Mark Class Attendance'}</h6>
        <div class="row g-2 align-items-end">
          <div class="col-md-5"><label class="form-label small fw-semibold">Subject</label><select id="att-sub" class="form-select">${subjects.map(s => `<option value="${s.id}">${esc(s.code)} — ${esc(s.name)} (${esc(s.className || '')})</option>`).join('')}</select></div>
          <div class="col-md-3"><label class="form-label small fw-semibold">Lecture Date</label><input type="date" id="att-date" class="form-control" value="${today}"></div>
          <div class="col-md-2"><button id="att-load" class="btn btn-cc-primary w-100">Load Roster</button></div>
          <div class="col-md-2"><button id="att-rep" class="btn btn-outline-secondary w-100">View Report</button></div>
        </div>
      </div>
      <div id="att-workspace"></div>`;

    const loadRoster = async () => {
      const subId = document.getElementById('att-sub').value;
      const date = document.getElementById('att-date').value;
      const ws = document.getElementById('att-workspace');
      CC_UI.loading(ws);
      const [students, existing] = await Promise.all([
        CC_API.get(`/academic/subjects/${subId}/students`),
        CC_API.get(`/academic/attendance/subject/${subId}/date/${date}`)
      ]);
      const exMap = {}; existing.forEach(r => exMap[r.studentId] = r.status);
      if (!students.length) { ws.innerHTML = CC_UI.empty('bi-people', 'No enrolled students for this subject'); return; }
      ws.innerHTML = `
        <div class="cc-table-wrap">
          <div class="p-3 border-bottom d-flex justify-content-between align-items-center">
            <span class="fw-bold">Students (${students.length}) — ${esc(date)}</span>
            <button class="btn btn-cc-teal btn-sm" id="att-save"><i class="bi bi-check2-all me-1"></i>Save Attendance</button>
          </div>
          <table class="table cc-table"><thead><tr><th>Roll No</th><th>Student Name</th><th>Status</th><th>Remarks</th></tr></thead>
          <tbody>${students.map(st => {
            const cur = exMap[st.id] || 'PRESENT';
            return `<tr data-sid="${st.id}">
              <td class="fw-semibold">${esc(st.rollNumber)}</td><td>${esc(st.fullName)}</td>
              <td><select class="form-select form-select-sm att-status" style="max-width:140px;">
                ${['PRESENT','ABSENT','LATE','EXCUSED'].map(o => `<option ${cur===o?'selected':''}>${o}</option>`).join('')}
              </select></td>
              <td><input type="text" class="form-control form-control-sm att-remark" placeholder="Optional note"></td>
            </tr>`;
          }).join('')}</tbody></table>
        </div>`;
      document.getElementById('att-save').onclick = async () => {
        const records = [...ws.querySelectorAll('tr[data-sid]')].map(tr => ({
          studentId: Number(tr.dataset.sid),
          status: tr.querySelector('.att-status').value,
          remarks: tr.querySelector('.att-remark').value || null
        }));
        try {
          await CC_API.post('/academic/attendance/mark', { subjectId: Number(subId), lectureDate: date, records });
          CC_UI.toast('Attendance saved and absent alerts sent!', 'success');
        } catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    };

    const loadReport = async () => {
      const subId = document.getElementById('att-sub').value;
      const ws = document.getElementById('att-workspace');
      CC_UI.loading(ws);
      const rep = await CC_API.get(`/academic/attendance/subject/${subId}/report`);
      ws.innerHTML = `<div class="cc-table-wrap"><div class="p-3 border-bottom fw-bold">Attendance Summary Report</div>
        <table class="table cc-table"><thead><tr><th>Roll No</th><th>Name</th><th>Attended</th><th>Total</th><th>%</th><th>Flag</th></tr></thead>
        <tbody>${rep.map(r => `<tr><td>${esc(r.rollNumber)}</td><td>${esc(r.studentName)}</td><td>${r.attendedLectures}</td><td>${r.totalLectures}</td>
          <td class="fw-bold ${r.shortage?'text-danger':'text-success'}">${r.percentage}%</td>
          <td>${r.shortage ? CC_UI.badge('Shortage','danger') : CC_UI.badge('OK','success')}</td></tr>`).join('')}</tbody></table></div>`;
    };

    document.getElementById('att-load').onclick = loadRoster;
    document.getElementById('att-rep').onclick = loadReport;
    loadRoster();
  }

  async function renderTimetable(el, canEdit = false) {
    CC_UI.loading(el);
    const slots = await CC_API.get('/academic/timetable');
    const days = ['MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY'];
    const grouped = {}; days.forEach(d => grouped[d] = []);
    slots.forEach(s => { if (grouped[s.dayOfWeek]) grouped[s.dayOfWeek].push(s); });

    el.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h5 class="fw-bold mb-0">Weekly Timetable</h5>
        ${canEdit ? `<button class="btn btn-cc-primary btn-sm" id="tt-add"><i class="bi bi-plus-lg me-1"></i>Add Slot</button>` : ''}
      </div>
      <div class="row g-3">${days.map(d => `
        <div class="col-md-6 col-xl-4">
          <div class="cc-card h-100">
            <h6 class="fw-bold text-primary border-bottom pb-2 mb-3">${d}</h6>
            ${grouped[d].length ? grouped[d].map(s => `
              <div class="p-2 mb-2 rounded-2 border bg-light d-flex justify-content-between align-items-start gap-2">
                <div>
                  <div class="fw-semibold small">${esc(s.subjectCode)} — ${esc(s.subjectName)}</div>
                  <div class="text-muted" style="font-size:.78rem;"><i class="bi bi-clock me-1"></i>${esc(s.startTime.slice(0,5))} – ${esc(s.endTime.slice(0,5))} · <i class="bi bi-geo-alt ms-1 me-1"></i>${esc(s.room)}</div>
                  <div class="text-muted" style="font-size:.75rem;">${esc(s.facultyName)} ${CC_UI.badge(s.sessionType, s.sessionType==='PRACTICAL'?'teal':'info')}</div>
                </div>
                ${canEdit ? `<div class="d-flex gap-1"><button class="btn btn-sm btn-outline-primary py-0 px-1 tt-edit" data-id="${s.id}"><i class="bi bi-pencil"></i></button><button class="btn btn-sm btn-outline-danger py-0 px-1 tt-del" data-id="${s.id}"><i class="bi bi-trash"></i></button></div>` : ''}
              </div>`).join('') : '<div class="small text-muted">No classes scheduled</div>'}
          </div>
        </div>`).join('')}</div>`;

    if (canEdit) {
      el.querySelectorAll('.tt-edit').forEach(b => b.onclick = async () => {
        const slot = slots.find(x => x.id === Number(b.dataset.id));
        const [classes, subjects] = await Promise.all([CC_API.get('/classes'), CC_API.get('/academic/subjects')]);
        CC_UI.openModal('Edit Timetable Slot', `
          <form id="tt-eform" class="row g-2">
            <div class="col-md-6"><label class="form-label small">Class</label><select name="classId" class="form-select">${classes.map(c=>`<option value="${c.id}" ${slot.classId===c.id?'selected':''}>${esc(c.name)}</option>`).join('')}</select></div>
            <div class="col-md-6"><label class="form-label small">Subject</label><select name="subjectId" class="form-select">${subjects.map(s=>`<option value="${s.id}" ${slot.subjectId===s.id?'selected':''}>${esc(s.code)} - ${esc(s.name)}</option>`).join('')}</select></div>
            <div class="col-md-4"><label class="form-label small">Day</label><select name="dayOfWeek" class="form-select">${days.map(d=>`<option ${slot.dayOfWeek===d?'selected':''}>${d}</option>`).join('')}</select></div>
            <div class="col-md-4"><label class="form-label small">Start</label><input type="time" name="startTime" class="form-control" value="${esc(slot.startTime.slice(0,5))}" required></div>
            <div class="col-md-4"><label class="form-label small">End</label><input type="time" name="endTime" class="form-control" value="${esc(slot.endTime.slice(0,5))}" required></div>
            <div class="col-md-6"><label class="form-label small">Room</label><input name="room" class="form-control" value="${esc(slot.room)}" required></div>
            <div class="col-md-6"><label class="form-label small">Type</label><select name="sessionType" class="form-select">${['LECTURE','PRACTICAL','TUTORIAL'].map(t=>`<option ${slot.sessionType===t?'selected':''}>${t}</option>`).join('')}</select></div>
            <div class="col-12 mt-3"><button type="submit" class="btn btn-cc-primary w-100">Save Changes</button></div>
          </form>`, (m, close) => {
          m.querySelector('#tt-eform').onsubmit = async (e) => {
            e.preventDefault();
            try { await CC_API.put(`/academic/timetable/${slot.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Slot updated!', 'success'); close(); renderTimetable(el, true); }
            catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      });
      el.querySelectorAll('.tt-del').forEach(b => b.onclick = async () => {
        if (!await CC_UI.confirmDialog('Remove Slot', 'Delete this timetable entry?')) return;
        await CC_API.del(`/academic/timetable/${b.dataset.id}`);
        CC_UI.toast('Removed', 'success'); renderTimetable(el, true);
      });
      document.getElementById('tt-add').onclick = async () => {
        const [classes, subjects] = await Promise.all([CC_API.get('/classes'), CC_API.get('/academic/subjects')]);
        CC_UI.openModal('Add Timetable Slot', `
          <form id="tt-form" class="row g-2">
            <div class="col-md-6"><label class="form-label small">Class</label><select name="classId" class="form-select">${classes.map(c=>`<option value="${c.id}">${esc(c.name)}</option>`).join('')}</select></div>
            <div class="col-md-6"><label class="form-label small">Subject</label><select name="subjectId" class="form-select">${subjects.map(s=>`<option value="${s.id}">${esc(s.code)} - ${esc(s.name)}</option>`).join('')}</select></div>
            <div class="col-md-4"><label class="form-label small">Day</label><select name="dayOfWeek" class="form-select">${days.map(d=>`<option>${d}</option>`).join('')}</select></div>
            <div class="col-md-4"><label class="form-label small">Start</label><input type="time" name="startTime" class="form-control" value="09:00" required></div>
            <div class="col-md-4"><label class="form-label small">End</label><input type="time" name="endTime" class="form-control" value="10:00" required></div>
            <div class="col-md-6"><label class="form-label small">Room</label><input name="room" class="form-control" required placeholder="Room 301"></div>
            <div class="col-md-6"><label class="form-label small">Type</label><select name="sessionType" class="form-select"><option>LECTURE</option><option>PRACTICAL</option><option>TUTORIAL</option></select></div>
            <div class="col-12 mt-3"><button type="submit" class="btn btn-cc-primary w-100">Save Slot</button></div>
          </form>`, (m, close) => {
          m.querySelector('#tt-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
              await CC_API.post('/academic/timetable', Object.fromEntries(new FormData(e.target)));
              CC_UI.toast('Slot added', 'success'); close(); renderTimetable(el, true);
            } catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      };
    }
  }

  async function renderMaterials(el, canUpload = false, page = 0) {
    CC_UI.loading(el);
    const [res, subjects] = await Promise.all([
      CC_API.get(`/academic/materials?page=${page}&size=12`),
      CC_API.get('/academic/subjects')
    ]);
    el.innerHTML = `
      <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div class="d-flex gap-2">
          <input id="mat-q" class="form-control form-control-sm" placeholder="Search notes..." style="width:220px;">
          <select id="mat-sub" class="form-select form-select-sm" style="width:200px;"><option value="">All Subjects</option>${subjects.map(s=>`<option value="${s.id}">${esc(s.code)} — ${esc(s.name)}</option>`).join('')}</select>
          <button id="mat-filter" class="btn btn-sm btn-outline-primary">Filter</button>
        </div>
        ${canUpload ? `<button id="mat-upload" class="btn btn-cc-primary btn-sm"><i class="bi bi-cloud-arrow-up me-1"></i>Upload Material</button>` : ''}
      </div>
      <div class="cc-table-wrap">
        <table class="table cc-table"><thead><tr><th>Title</th><th>Subject</th><th>Type</th><th>Size</th><th>Uploaded By</th><th>Downloads</th><th>Action</th></tr></thead>
        <tbody id="mat-rows">${materialRows(res.content, canUpload)}</tbody></table>
      </div>
      ${CC_UI.pagination(res)}`;

    const bindActions = () => {
      el.querySelectorAll('.mat-edit').forEach(b => b.onclick = () => {
        const mItem = res.content.find(x => x.id === Number(b.dataset.id));
        if (!mItem) return;
        CC_UI.openModal('Edit Study Material', `
          <form id="mat-eform" class="d-grid gap-2">
            <div><label class="form-label small">Title *</label><input name="title" class="form-control" value="${esc(mItem.title)}" required></div>
            <div><label class="form-label small">Subject *</label><select name="subjectId" class="form-select">${subjects.map(s=>`<option value="${s.id}" ${mItem.subjectId===s.id?'selected':''}>${esc(s.code)} — ${esc(s.name)}</option>`).join('')}</select></div>
            <div><label class="form-label small">Category</label><select name="category" class="form-select">${['NOTES','SLIDES','LAB_MANUAL','CHEAT_SHEET','QUESTION_BANK'].map(c=>`<option ${mItem.category===c?'selected':''}>${c}</option>`).join('')}</select></div>
            <div><label class="form-label small">Description</label><textarea name="description" rows="2" class="form-control">${esc(mItem.description||'')}</textarea></div>
            <button type="submit" class="btn btn-cc-primary mt-2">Save Changes</button>
          </form>`, (m, close) => {
          m.querySelector('#mat-eform').onsubmit = async (e) => {
            e.preventDefault();
            try { await CC_API.put(`/academic/materials/${mItem.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Material updated!', 'success'); close(); renderMaterials(el, canUpload, page); }
            catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      });
      el.querySelectorAll('.mat-del').forEach(b => b.onclick = async () => {
        if (!await CC_UI.confirmDialog('Delete Material', 'Permanently delete this file?')) return;
        try { await CC_API.del(`/academic/materials/${b.dataset.id}`); CC_UI.toast('Deleted', 'success'); renderMaterials(el, canUpload, page); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      });
    };
    bindActions();
    CC_UI.bindPagination(el, (p) => renderMaterials(el, canUpload, p));

    document.getElementById('mat-filter').onclick = async () => {
      const q = document.getElementById('mat-q').value;
      const subId = document.getElementById('mat-sub').value;
      const data = await CC_API.get(`/academic/materials?q=${encodeURIComponent(q)}${subId ? '&subjectId='+subId : ''}`);
      document.getElementById('mat-rows').innerHTML = materialRows(data.content, canUpload);
      bindActions();
    };
    if (canUpload) {
      document.getElementById('mat-upload').onclick = () => {
        CC_UI.openModal('Upload Study Material', `
          <form id="mat-form" class="d-grid gap-2">
            <div><label class="form-label small">Title *</label><input name="title" class="form-control" required></div>
            <div><label class="form-label small">Subject *</label><select name="subjectId" class="form-select">${subjects.map(s=>`<option value="${s.id}">${esc(s.code)} — ${esc(s.name)}</option>`).join('')}</select></div>
            <div><label class="form-label small">Category</label><select name="category" class="form-select"><option>NOTES</option><option>SLIDES</option><option>LAB_MANUAL</option><option>CHEAT_SHEET</option><option>QUESTION_BANK</option></select></div>
            <div><label class="form-label small">Description</label><textarea name="description" rows="2" class="form-control"></textarea></div>
            <div><label class="form-label small">File (PDF, PPT, PPTX, DOC, DOCX, TXT) *</label><input type="file" name="file" class="form-control" required accept=".pdf,.ppt,.pptx,.doc,.docx,.txt"></div>
            <button type="submit" class="btn btn-cc-primary mt-2">Upload File</button>
          </form>`, (m, close) => {
          m.querySelector('#mat-form').onsubmit = async (e) => {
            e.preventDefault();
            try {
              await CC_API.upload('/academic/materials', new FormData(e.target));
              CC_UI.toast('Material uploaded!', 'success'); close(); renderMaterials(el, true, 0);
            } catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      };
    }
  }

  function materialRows(list, canDelete) {
    if (!list.length) return `<tr><td colspan="7">${CC_UI.empty('bi-folder2-open', 'No study materials found')}</td></tr>`;
    return list.map(m => `<tr>
      <td><div class="fw-semibold">${esc(m.title)}</div><div class="small text-muted">${esc(m.originalFileName)}</div></td>
      <td>${CC_UI.badge(m.subjectCode, 'info')} <span class="small">Sem ${m.semester}</span></td>
      <td>${CC_UI.badge(m.fileType, 'teal')}</td>
      <td class="small">${CC_UI.fmtBytes(m.fileSize)}</td>
      <td class="small">${esc(m.facultyName)}</td>
      <td class="small">${m.downloadCount}</td>
      <td class="text-nowrap">
        <a href="${m.downloadUrl}" class="btn btn-sm btn-outline-primary py-1"><i class="bi bi-download"></i></a>
        ${canDelete ? `<button class="btn btn-sm btn-outline-secondary py-1 mat-edit" data-id="${m.id}"><i class="bi bi-pencil"></i></button> <button class="btn btn-sm btn-outline-danger py-1 mat-del" data-id="${m.id}"><i class="bi bi-trash"></i></button>` : ''}
      </td>
    </tr>`).join('');
  }

  async function renderAssignments(el, role = 'STUDENT') {
    CC_UI.loading(el);
    const [res, subjects] = await Promise.all([CC_API.get('/academic/assignments?size=30'), CC_API.get('/academic/subjects')]);
    const canManage = role === 'FACULTY' || role === 'ADMIN';
    el.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h5 class="fw-bold mb-0">Assignments & Submissions</h5>
        ${canManage ? `<button id="asg-new" class="btn btn-cc-primary btn-sm"><i class="bi bi-plus-lg me-1"></i>Create Assignment</button>` : ''}
      </div>
      <div class="row g-3">${res.content.length ? res.content.map(a => {
        const ms = a.mySubmission;
        return `<div class="col-md-6"><div class="cc-card h-100 d-flex flex-column">
          <div class="d-flex justify-content-between align-items-start mb-2">
            <div>${CC_UI.badge(a.subjectCode, 'info')} ${CC_UI.badge(`Max ${a.maxMarks} pts`, 'muted')}</div>
            ${ms ? CC_UI.statusBadge(ms.status) : CC_UI.badge('PENDING', 'warning')}
          </div>
          <h6 class="fw-bold">${esc(a.title)}</h6>
          <p class="small text-muted flex-grow-1">${esc(a.description)}</p>
          <div class="small text-muted mb-2"><i class="bi bi-calendar-event me-1"></i>Due: ${CC_UI.fmtDateTime(a.dueDate)} · ${esc(a.facultyName)}</div>
          ${ms && ms.marksObtained !== null && ms.marksObtained !== undefined ? `<div class="alert alert-success py-1 px-2 small mb-2">Score: <strong>${ms.marksObtained}/${a.maxMarks}</strong> ${ms.feedback ? '— '+esc(ms.feedback) : ''}</div>` : ''}
          <div class="d-flex gap-2 mt-auto">
            ${a.hasAttachment ? `<a href="/api/v1/academic/assignments/${a.id}/attachment" class="btn btn-sm btn-outline-secondary"><i class="bi bi-paperclip"></i> Brief</a>` : ''}
            ${role === 'STUDENT' ? `<button class="btn btn-sm btn-cc-primary asg-submit" data-id="${a.id}" data-title="${esc(a.title)}">${ms ? 'Resubmit' : 'Submit Work'}</button>` : ''}
            ${canManage ? `<button class="btn btn-sm btn-cc-navy asg-subs" data-id="${a.id}" data-title="${esc(a.title)}">View Submissions</button>
              <button class="btn btn-sm btn-outline-primary asg-edit" data-id="${a.id}"><i class="bi bi-pencil"></i> Edit</button>
              <button class="btn btn-sm btn-outline-danger asg-del" data-id="${a.id}"><i class="bi bi-trash"></i></button>` : ''}
          </div>
        </div></div>`;
      }).join('') : `<div class="col-12">${CC_UI.empty('bi-journal-check', 'No assignments published yet')}</div>`}</div>`;

    el.querySelectorAll('.asg-submit').forEach(b => b.onclick = () => {
      CC_UI.openModal('Submit: ' + b.dataset.title, `
        <form id="sub-form" class="d-grid gap-3">
          <div><label class="form-label small">Notes / Git Link / Answer</label><textarea name="submissionText" rows="4" class="form-control" placeholder="Paste repo link or notes..."></textarea></div>
          <div><label class="form-label small">Attachment (optional)</label><input type="file" name="file" class="form-control"></div>
          <button type="submit" class="btn btn-cc-primary">Submit Assignment</button>
        </form>`, (m, close) => {
        m.querySelector('#sub-form').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.upload(`/academic/assignments/${b.dataset.id}/submit`, new FormData(e.target)); CC_UI.toast('Submitted!', 'success'); close(); renderAssignments(el, role); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    });

    el.querySelectorAll('.asg-subs').forEach(b => b.onclick = async () => {
      const subs = await CC_API.get(`/academic/assignments/${b.dataset.id}/submissions`);
      CC_UI.openModal('Submissions: ' + b.dataset.title, subs.length ? `
        <div class="table-responsive"><table class="table table-sm"><thead><tr><th>Student</th><th>Submitted</th><th>Status</th><th>Grade</th><th>Action</th></tr></thead>
        <tbody>${subs.map(s => `<tr>
          <td><div class="fw-semibold small">${esc(s.studentName)}</div><div class="text-muted" style="font-size:.75rem;">${esc(s.rollNumber)}</div><div class="small">${esc(s.submissionText||'')}</div>
          ${s.hasFile ? `<a href="/api/v1/academic/submissions/${s.id}/download" class="small"><i class="bi bi-download"></i> ${esc(s.fileOriginalName)}</a>` : ''}</td>
          <td class="small">${CC_UI.fmtDateTime(s.submittedAt)}</td>
          <td>${CC_UI.statusBadge(s.status)}</td>
          <td class="small fw-bold">${s.marksObtained != null ? s.marksObtained + '/' + s.maxMarks : '—'}</td>
          <td><button class="btn btn-sm btn-outline-primary grade-btn" data-sid="${s.id}" data-max="${s.maxMarks}">Grade</button></td>
        </tr>`).join('')}</tbody></table></div>` : CC_UI.empty('bi-inbox', 'No submissions yet'), (m, close) => {
        m.querySelectorAll('.grade-btn').forEach(gb => gb.onclick = () => {
          const marks = prompt(`Enter marks (0 - ${gb.dataset.max}):`);
          if (marks === null) return;
          const feedback = prompt('Feedback comment (optional):') || '';
          CC_API.patch(`/academic/submissions/${gb.dataset.sid}/grade`, { marks: Number(marks), feedback })
            .then(() => { CC_UI.toast('Graded & student notified!', 'success'); close(); })
            .catch(err => CC_UI.toast(err.message, 'error'));
        });
      }, 'modal-lg');
    });

    if (canManage) {
      el.querySelectorAll('.asg-edit').forEach(b => b.onclick = () => {
        const a = res.content.find(x => x.id === Number(b.dataset.id));
        CC_UI.openModal('Edit Assignment', `
          <form id="asg-eform" class="d-grid gap-2">
            <div><label class="form-label small">Title *</label><input name="title" class="form-control" value="${esc(a.title)}" required></div>
            <div><label class="form-label small">Subject *</label><select name="subjectId" class="form-select">${subjects.map(s=>`<option value="${s.id}" ${a.subjectId===s.id?'selected':''}>${esc(s.code)} — ${esc(s.name)}</option>`).join('')}</select></div>
            <div><label class="form-label small">Description *</label><textarea name="description" rows="3" class="form-control" required>${esc(a.description)}</textarea></div>
            <div class="row g-2">
              <div class="col-md-5"><label class="form-label small">Due Date *</label><input type="datetime-local" name="dueDate" class="form-control" value="${esc(a.dueDate.slice(0,16))}" required></div>
              <div class="col-md-3"><label class="form-label small">Max Marks</label><input type="number" name="maxMarks" value="${a.maxMarks}" class="form-control" required></div>
              <div class="col-md-4"><label class="form-label small">Status</label><select name="status" class="form-select">${['DRAFT','PUBLISHED','CLOSED'].map(st=>`<option ${a.status===st?'selected':''}>${st}</option>`).join('')}</select></div>
            </div>
            <button type="submit" class="btn btn-cc-primary mt-2">Save Changes</button>
          </form>`, (m, close) => {
          m.querySelector('#asg-eform').onsubmit = async (e) => {
            e.preventDefault();
            try { await CC_API.put(`/academic/assignments/${a.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Assignment updated!', 'success'); close(); renderAssignments(el, role); }
            catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      });
      el.querySelectorAll('.asg-del').forEach(b => b.onclick = async () => {
        if (!await CC_UI.confirmDialog('Delete Assignment', 'Delete this assignment and all submissions?')) return;
        try { await CC_API.del(`/academic/assignments/${b.dataset.id}`); CC_UI.toast('Deleted', 'success'); renderAssignments(el, role); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      });
      document.getElementById('asg-new').onclick = () => {
        CC_UI.openModal('Create Assignment', `
          <form id="asg-form" class="d-grid gap-2">
            <div><label class="form-label small">Title *</label><input name="title" class="form-control" required></div>
            <div><label class="form-label small">Subject *</label><select name="subjectId" class="form-select">${subjects.map(s=>`<option value="${s.id}">${esc(s.code)} — ${esc(s.name)}</option>`).join('')}</select></div>
            <div><label class="form-label small">Description *</label><textarea name="description" rows="3" class="form-control" required></textarea></div>
            <div class="row g-2">
              <div class="col-md-6"><label class="form-label small">Due Date *</label><input type="datetime-local" name="dueDate" class="form-control" required></div>
              <div class="col-md-6"><label class="form-label small">Max Marks</label><input type="number" name="maxMarks" value="50" class="form-control" required></div>
            </div>
            <div><label class="form-label small">Attachment (optional)</label><input type="file" name="file" class="form-control"></div>
            <button type="submit" class="btn btn-cc-primary mt-2">Publish Assignment</button>
          </form>`, (m, close) => {
          m.querySelector('#asg-form').onsubmit = async (e) => {
            e.preventDefault();
            try { await CC_API.upload('/academic/assignments', new FormData(e.target)); CC_UI.toast('Assignment published!', 'success'); close(); renderAssignments(el, role); }
            catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      };
    }
  }

  async function renderExams(el, canManage = false) {
    CC_UI.loading(el);
    const [exams, subjects] = await Promise.all([CC_API.get('/academic/exams'), CC_API.get('/academic/subjects')]);
    el.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h5 class="fw-bold mb-0">Examinations & Results</h5>
        ${canManage ? `<button id="ex-new" class="btn btn-cc-primary btn-sm"><i class="bi bi-plus-lg me-1"></i>Schedule Exam</button>` : ''}
      </div>
      <div class="cc-table-wrap"><table class="table cc-table">
        <thead><tr><th>Exam</th><th>Subject</th><th>Type</th><th>Date & Time</th><th>Room</th><th>Score / Grade</th>${canManage?'<th>Action</th>':''}</tr></thead>
        <tbody>${exams.length ? exams.map(x => `<tr>
          <td class="fw-semibold">${esc(x.title)}</td><td>${CC_UI.badge(x.subjectCode,'info')} ${esc(x.subjectName)}</td>
          <td>${CC_UI.badge(x.examType,'teal')}</td>
          <td class="small">${esc(x.examDate)} ${x.startTime ? esc(x.startTime.slice(0,5)) : ''}</td>
          <td class="small">${esc(x.room || 'TBA')}</td>
          <td>${x.marksObtained != null ? `<strong>${x.marksObtained}/${x.maxMarks}</strong> ${CC_UI.badge(x.grade,'success')}` : '<span class="text-muted small">Pending</span>'}</td>
          ${canManage ? `<td class="text-nowrap"><button class="btn btn-sm btn-outline-primary py-0 me-1 ex-edit" data-id="${x.id}"><i class="bi bi-pencil"></i> Edit</button><button class="btn btn-sm btn-outline-danger py-0 ex-del" data-id="${x.id}"><i class="bi bi-trash"></i></button></td>` : ''}
        </tr>`).join('') : `<tr><td colspan="${canManage?7:6}">${CC_UI.empty('bi-clipboard-check','No exams scheduled')}</td></tr>`}</tbody></table></div>`;
    if (canManage) {
      el.querySelectorAll('.ex-edit').forEach(b => b.onclick = () => {
        const x = exams.find(i => i.id === Number(b.dataset.id));
        CC_UI.openModal('Edit Examination', `
          <form id="ex-eform" class="row g-2">
            <div class="col-12"><label class="form-label small">Title *</label><input name="title" class="form-control" value="${esc(x.title)}" required></div>
            <div class="col-md-6"><label class="form-label small">Subject</label><select name="subjectId" class="form-select">${subjects.map(s=>`<option value="${s.id}" ${x.subjectId===s.id?'selected':''}>${esc(s.code)} - ${esc(s.name)}</option>`).join('')}</select></div>
            <div class="col-md-6"><label class="form-label small">Type</label><select name="examType" class="form-select">${['MIDTERM','FINAL','QUIZ','PRACTICAL','UNIT_TEST'].map(t=>`<option ${x.examType===t?'selected':''}>${t}</option>`).join('')}</select></div>
            <div class="col-md-4"><label class="form-label small">Date</label><input type="date" name="examDate" class="form-control" value="${esc(x.examDate)}" required></div>
            <div class="col-md-4"><label class="form-label small">Room</label><input name="room" class="form-control" value="${esc(x.room||'')}"></div>
            <div class="col-md-4"><label class="form-label small">Max Marks</label><input type="number" name="maxMarks" class="form-control" value="${x.maxMarks}"></div>
            <div class="col-12 mt-2"><button type="submit" class="btn btn-cc-primary w-100">Save Changes</button></div>
          </form>`, (m, close) => {
          m.querySelector('#ex-eform').onsubmit = async (e) => {
            e.preventDefault();
            try { await CC_API.put(`/academic/exams/${x.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Updated!', 'success'); close(); renderExams(el, true); }
            catch (err) { CC_UI.toast(err.message, 'error'); }
          };
        });
      });
      el.querySelectorAll('.ex-del').forEach(b => b.onclick = async () => {
        if (!await CC_UI.confirmDialog('Delete Exam', 'Remove this examination?')) return;
        await CC_API.del(`/academic/exams/${b.dataset.id}`); CC_UI.toast('Deleted', 'success'); renderExams(el, true);
      });
      document.getElementById('ex-new').onclick = () => CC_UI.openModal('Schedule Examination', `
        <form id="ex-form" class="row g-2">
          <div class="col-12"><label class="form-label small">Title *</label><input name="title" class="form-control" required></div>
          <div class="col-md-6"><label class="form-label small">Subject</label><select name="subjectId" class="form-select">${subjects.map(s=>`<option value="${s.id}">${esc(s.code)} - ${esc(s.name)}</option>`).join('')}</select></div>
          <div class="col-md-6"><label class="form-label small">Type</label><select name="examType" class="form-select"><option>MIDTERM</option><option>FINAL</option><option>QUIZ</option><option>PRACTICAL</option><option>UNIT_TEST</option></select></div>
          <div class="col-md-4"><label class="form-label small">Date</label><input type="date" name="examDate" class="form-control" required></div>
          <div class="col-md-4"><label class="form-label small">Room</label><input name="room" class="form-control" value="Hall A"></div>
          <div class="col-md-4"><label class="form-label small">Max Marks</label><input type="number" name="maxMarks" class="form-control" value="100"></div>
          <div class="col-12 mt-2"><button type="submit" class="btn btn-cc-primary w-100">Save Exam</button></div>
        </form>`, (m, close) => {
        m.querySelector('#ex-form').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.post('/academic/exams', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Scheduled!', 'success'); close(); renderExams(el, true); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    }
  }

  return { renderStudentAttendance, renderFacultyAttendance, renderTimetable, renderMaterials, renderAssignments, renderExams };
})();
