(async () => {
  const esc = CC_UI.esc;
  const user = await CC_AUTH.requireRole('ADMIN');
  if (!user) return;
  document.getElementById('topUserName').textContent = user.fullName;

  const MENU = [
    { group: 'Overview', items: [
      { id: 'dashboard', label: 'Dashboard', icon: 'bi-grid-1x2-fill' },
      { id: 'reports', label: 'Reports and Analytics', icon: 'bi-bar-chart-line' }
    ]},
    { group: 'Users & Academics', items: [
      { id: 'students', label: 'Student Management', icon: 'bi-people' },
      { id: 'faculty', label: 'Faculty Management', icon: 'bi-person-workspace' },
      { id: 'departments', label: 'Department Management', icon: 'bi-building' },
      { id: 'courses', label: 'Course Management', icon: 'bi-diagram-3' },
      { id: 'subjects', label: 'Subject Management', icon: 'bi-book' },
      { id: 'classes', label: 'Class Management', icon: 'bi-easel' },
      { id: 'timetable', label: 'Timetable Management', icon: 'bi-calendar-week' },
      { id: 'attendance', label: 'Attendance Overview', icon: 'bi-calendar2-check' },
      { id: 'materials', label: 'Study Materials', icon: 'bi-folder2-open' },
      { id: 'assignments', label: 'Assignment Overview', icon: 'bi-journal-text' }
    ]},
    { group: 'Campus & Moderation', items: [
      { id: 'announcements', label: 'Announcements', icon: 'bi-megaphone' },
      { id: 'events', label: 'Event Management', icon: 'bi-calendar-event' },
      { id: 'community-mod', label: 'Community Moderation', icon: 'bi-shield-exclamation' },
      { id: 'marketplace-mod', label: 'Marketplace Moderation', icon: 'bi-bag-check' },
      { id: 'lostfound', label: 'Lost and Found', icon: 'bi-search' },
      { id: 'map', label: 'Campus Locations', icon: 'bi-map' },
      { id: 'library', label: 'Library Management', icon: 'bi-book-half' },
      { id: 'placements', label: 'Placement Management', icon: 'bi-briefcase' },
      { id: 'complaints', label: 'Complaint Management', icon: 'bi-life-preserver' }
    ]},
    { group: 'System', items: [
      { id: 'settings', label: 'System Settings', icon: 'bi-gear' },
      { id: 'audit', label: 'Audit Logs', icon: 'bi-journal-code' },
      { id: 'logout', label: 'Logout', icon: 'bi-box-arrow-right' }
    ]}
  ];

  const nav = document.getElementById('sidebarNav');
  nav.innerHTML = MENU.map(g => `<div class="cc-nav-section-label">${g.group}</div>` +
    g.items.map(i => `<button class="cc-sidebar-link" data-nav="${i.id}"><i class="bi ${i.icon}"></i><span>${i.label}</span></button>`).join('')).join('');

  const root = document.getElementById('viewRoot'), titleEl = document.getElementById('pageTitle');
  const sb = document.getElementById('sidebar'), bd = document.getElementById('sidebarBackdrop');
  document.getElementById('openSidebar').onclick = () => { sb.classList.add('open'); bd.classList.add('show'); };
  document.getElementById('closeSidebar').onclick = bd.onclick = () => { sb.classList.remove('open'); bd.classList.remove('show'); };

  async function renderOverview() {
    CC_UI.loading(root);
    const d = await CC_API.get('/dashboard/admin');
    root.innerHTML = `
      <div class="row g-3 mb-4">
        <div class="col-6 col-xl-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-primary bg-opacity-10 text-primary"><i class="bi bi-people"></i></div><div><div class="cc-kpi-val">${d.totalStudents}</div><div class="cc-kpi-lbl">Students</div></div></div></div>
        <div class="col-6 col-xl-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-success bg-opacity-10 text-success"><i class="bi bi-person-workspace"></i></div><div><div class="cc-kpi-val">${d.totalFaculty}</div><div class="cc-kpi-lbl">Faculty</div></div></div></div>
        <div class="col-6 col-xl-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-warning bg-opacity-10 text-warning"><i class="bi bi-life-preserver"></i></div><div><div class="cc-kpi-val">${d.openComplaints}</div><div class="cc-kpi-lbl">Open Tickets</div></div></div></div>
        <div class="col-6 col-xl-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-danger bg-opacity-10 text-danger"><i class="bi bi-flag"></i></div><div><div class="cc-kpi-val">${d.openReports}</div><div class="cc-kpi-lbl">Pending Reports</div></div></div></div>
      </div>
      <div class="row g-4">
        <div class="col-lg-7"><div class="cc-card h-100"><h6 class="fw-bold mb-3">Department Breakdown</h6><canvas id="adm-dept-chart" height="150"></canvas></div></div>
        <div class="col-lg-5"><div class="cc-card h-100"><h6 class="fw-bold mb-3">Recent Platform Activity</h6>
          <div class="d-grid gap-2 small">
            <div class="d-flex justify-content-between py-2 border-bottom"><span>Active User Accounts</span><strong>${d.activeUsers}</strong></div>
            <div class="d-flex justify-content-between py-2 border-bottom"><span>Departments</span><strong>${d.totalDepartments}</strong></div>
            <div class="d-flex justify-content-between py-2 border-bottom"><span>Subjects</span><strong>${d.totalSubjects}</strong></div>
            <div class="d-flex justify-content-between py-2 border-bottom"><span>Events</span><strong>${d.totalEvents}</strong></div>
            <div class="d-flex justify-content-between py-2"><span>Announcements</span><strong>${d.totalAnnouncements}</strong></div>
          </div>
        </div></div>
      </div>`;
    if (window.Chart && d.departmentBreakdown.length) {
      new Chart(document.getElementById('adm-dept-chart'), {
        type: 'bar',
        data: {
          labels: d.departmentBreakdown.map(x=>x.code),
          datasets: [
            { label: 'Students', data: d.departmentBreakdown.map(x=>x.students), backgroundColor: '#1D4ED8', borderRadius: 5 },
            { label: 'Faculty', data: d.departmentBreakdown.map(x=>x.faculty), backgroundColor: '#0D9488', borderRadius: 5 },
            { label: 'Subjects', data: d.departmentBreakdown.map(x=>x.subjects), backgroundColor: '#0B1F3A', borderRadius: 5 }
          ]
        }
      });
    }
  }

  async function renderStudents() {
    const [res, depts, courses, classes] = await Promise.all([
      CC_API.get('/admin/students?size=50'), CC_API.get('/departments'), CC_API.get('/courses'), CC_API.get('/classes')
    ]);
    root.innerHTML = `<div class="d-flex justify-content-between mb-3"><h5 class="fw-bold mb-0">Student Accounts (${res.totalElements})</h5><button id="st-new" class="btn btn-cc-primary btn-sm">+ Add Student</button></div>
      <div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>Roll No</th><th>Name & Email</th><th>Department / Class</th><th>CGPA</th><th>Status</th><th>Action</th></tr></thead>
      <tbody>${res.content.map(s=>`<tr><td class="fw-semibold">${esc(s.rollNumber)}</td><td>${esc(s.fullName)}<br><small class="text-muted">${esc(s.email)}</small></td><td class="small">${esc(s.departmentName||'-')} · ${esc(s.className||'-')}</td><td>${s.cgpa}</td><td>${s.active?CC_UI.badge('Active','success'):CC_UI.badge('Inactive','danger')}</td>
      <td class="text-nowrap">
        <button class="btn btn-sm btn-outline-primary py-0 me-1 st-edit" data-id="${s.id}"><i class="bi bi-pencil"></i> Edit</button>
        <button class="btn btn-sm btn-outline-${s.active?'danger':'success'} py-0 usr-tog" data-uid="${s.userId}" data-next="${!s.active}">${s.active?'Deactivate':'Activate'}</button>
      </td></tr>`).join('')}</tbody></table></div>`;
    root.querySelectorAll('.usr-tog').forEach(b => b.onclick = async () => {
      await CC_API.patch(`/admin/users/${b.dataset.uid}/status`, { active: b.dataset.next === 'true' });
      CC_UI.toast('Status updated', 'success'); renderStudents();
    });
    root.querySelectorAll('.st-edit').forEach(b => b.onclick = () => {
      const s = res.content.find(x => x.id === Number(b.dataset.id));
      CC_UI.openModal('Edit Student — ' + s.rollNumber, `
        <form id="se" class="row g-2">
          <div class="col-6"><label class="form-label small">Full Name *</label><input name="fullName" class="form-control" value="${esc(s.fullName)}" required></div>
          <div class="col-6"><label class="form-label small">Phone</label><input name="phone" class="form-control" value="${esc(s.phone||'')}"></div>
          <div class="col-6"><label class="form-label small">Department</label><select name="departmentId" class="form-select">${depts.map(d=>`<option value="${d.id}" ${s.departmentId===d.id?'selected':''}>${esc(d.name)}</option>`).join('')}</select></div>
          <div class="col-6"><label class="form-label small">Course</label><select name="courseId" class="form-select">${courses.map(c=>`<option value="${c.id}" ${s.courseId===c.id?'selected':''}>${esc(c.name)}</option>`).join('')}</select></div>
          <div class="col-6"><label class="form-label small">Class</label><select name="classId" class="form-select">${classes.map(c=>`<option value="${c.id}" ${s.classId===c.id?'selected':''}>${esc(c.name)}</option>`).join('')}</select></div>
          <div class="col-3"><label class="form-label small">Semester</label><input type="number" name="currentSemester" class="form-control" value="${s.currentSemester||1}"></div>
          <div class="col-3"><label class="form-label small">CGPA</label><input type="number" step="0.01" min="0" max="10" name="cgpa" class="form-control" value="${s.cgpa||0}"></div>
          <div class="col-6"><label class="form-label small">Academic Year</label><input name="academicYear" class="form-control" value="${esc(s.academicYear||'2026-27')}"></div>
          <div class="col-6"><label class="form-label small">Status</label><select name="active" class="form-select"><option value="true" ${s.active?'selected':''}>Active</option><option value="false" ${!s.active?'selected':''}>Inactive</option></select></div>
          <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Save Changes</button></div>
        </form>`, (m, close) => {
        m.querySelector('#se').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.put(`/admin/students/${s.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Student updated!', 'success'); close(); renderStudents(); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    });
    document.getElementById('st-new').onclick = () => CC_UI.openModal('Create Student Account', `
      <form id="sf" class="row g-2">
        <div class="col-6"><label class="form-label small">Full Name *</label><input name="fullName" class="form-control" required></div>
        <div class="col-6"><label class="form-label small">Roll No *</label><input name="rollNumber" class="form-control" required></div>
        <div class="col-6"><label class="form-label small">Email *</label><input type="email" name="email" class="form-control" required></div>
        <div class="col-6"><label class="form-label small">Temp Password *</label><input type="password" name="password" minlength="8" class="form-control" required></div>
        <div class="col-6"><label class="form-label small">Department</label><select name="departmentId" class="form-select">${depts.map(d=>`<option value="${d.id}">${esc(d.name)}</option>`).join('')}</select></div>
        <div class="col-6"><label class="form-label small">Class</label><select name="classId" class="form-select">${classes.map(c=>`<option value="${c.id}">${esc(c.name)}</option>`).join('')}</select></div>
        <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Create Student</button></div>
      </form>`, (m, close) => {
      m.querySelector('#sf').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.post('/admin/students', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Created!', 'success'); close(); renderStudents(); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
  }

  async function renderFaculty() {
    const [res, depts] = await Promise.all([CC_API.get('/admin/faculty?size=50'), CC_API.get('/departments')]);
    root.innerHTML = `<div class="d-flex justify-content-between mb-3"><h5 class="fw-bold mb-0">Faculty Accounts (${res.totalElements})</h5><button id="fc-new" class="btn btn-cc-primary btn-sm">+ Add Faculty</button></div>
      <div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>Emp ID</th><th>Name & Email</th><th>Department</th><th>Designation</th><th>Status</th><th>Action</th></tr></thead>
      <tbody>${res.content.map(f=>`<tr><td class="fw-semibold">${esc(f.employeeId)}</td><td>${esc(f.fullName)}<br><small class="text-muted">${esc(f.email)}</small></td><td class="small">${esc(f.departmentName||'-')}</td><td class="small">${esc(f.designation||'-')}</td><td>${f.active?CC_UI.badge('Active','success'):CC_UI.badge('Inactive','danger')}</td>
      <td class="text-nowrap">
        <button class="btn btn-sm btn-outline-primary py-0 me-1 fc-edit" data-id="${f.id}"><i class="bi bi-pencil"></i> Edit</button>
        <button class="btn btn-sm btn-outline-${f.active?'danger':'success'} py-0 usr-tog" data-uid="${f.userId}" data-next="${!f.active}">${f.active?'Deactivate':'Activate'}</button>
      </td></tr>`).join('')}</tbody></table></div>`;
    root.querySelectorAll('.usr-tog').forEach(b => b.onclick = async () => {
      await CC_API.patch(`/admin/users/${b.dataset.uid}/status`, { active: b.dataset.next === 'true' }); CC_UI.toast('Updated', 'success'); renderFaculty();
    });
    root.querySelectorAll('.fc-edit').forEach(b => b.onclick = () => {
      const f = res.content.find(x => x.id === Number(b.dataset.id));
      CC_UI.openModal('Edit Faculty — ' + f.employeeId, `
        <form id="fe" class="row g-2">
          <div class="col-6"><label class="form-label small">Full Name *</label><input name="fullName" class="form-control" value="${esc(f.fullName)}" required></div>
          <div class="col-6"><label class="form-label small">Phone</label><input name="phone" class="form-control" value="${esc(f.phone||'')}"></div>
          <div class="col-6"><label class="form-label small">Department</label><select name="departmentId" class="form-select">${depts.map(d=>`<option value="${d.id}" ${f.departmentId===d.id?'selected':''}>${esc(d.name)}</option>`).join('')}</select></div>
          <div class="col-6"><label class="form-label small">Designation</label><input name="designation" class="form-control" value="${esc(f.designation||'')}"></div>
          <div class="col-6"><label class="form-label small">Specialization</label><input name="specialization" class="form-control" value="${esc(f.specialization||'')}"></div>
          <div class="col-6"><label class="form-label small">Qualification</label><input name="qualification" class="form-control" value="${esc(f.qualification||'')}"></div>
          <div class="col-6"><label class="form-label small">Office Room</label><input name="officeRoom" class="form-control" value="${esc(f.officeRoom||'')}"></div>
          <div class="col-6"><label class="form-label small">Office Hours</label><input name="officeHours" class="form-control" value="${esc(f.officeHours||'')}"></div>
          <div class="col-6"><label class="form-label small">Status</label><select name="active" class="form-select"><option value="true" ${f.active?'selected':''}>Active</option><option value="false" ${!f.active?'selected':''}>Inactive</option></select></div>
          <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Save Changes</button></div>
        </form>`, (m, close) => {
        m.querySelector('#fe').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.put(`/admin/faculty/${f.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Faculty updated!', 'success'); close(); renderFaculty(); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    });
    document.getElementById('fc-new').onclick = () => CC_UI.openModal('Create Faculty Account', `
      <form id="ff" class="row g-2">
        <div class="col-6"><label class="form-label small">Full Name *</label><input name="fullName" class="form-control" required></div>
        <div class="col-6"><label class="form-label small">Employee ID *</label><input name="employeeId" class="form-control" required></div>
        <div class="col-6"><label class="form-label small">Email *</label><input type="email" name="email" class="form-control" required></div>
        <div class="col-6"><label class="form-label small">Password *</label><input type="password" name="password" minlength="8" class="form-control" required></div>
        <div class="col-6"><label class="form-label small">Department</label><select name="departmentId" class="form-select">${depts.map(d=>`<option value="${d.id}">${esc(d.name)}</option>`).join('')}</select></div>
        <div class="col-6"><label class="form-label small">Designation</label><input name="designation" class="form-control" value="Assistant Professor"></div>
        <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Create Faculty</button></div>
      </form>`, (m, close) => {
      m.querySelector('#ff').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.post('/admin/faculty', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Created!', 'success'); close(); renderFaculty(); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
  }

  async function renderDepartments() {
    const depts = await CC_API.get('/departments');
    root.innerHTML = `<div class="d-flex justify-content-between mb-3"><h5 class="fw-bold mb-0">Departments</h5><button id="d-new" class="btn btn-cc-primary btn-sm">+ Add Department</button></div>
      <div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>Code</th><th>Name</th><th>HOD</th><th>Description</th><th>Action</th></tr></thead>
      <tbody>${depts.map(d=>`<tr><td>${CC_UI.badge(d.code,'info')}</td><td class="fw-semibold">${esc(d.name)}</td><td>${esc(d.headOfDepartment||'-')}</td><td class="small text-muted">${esc(d.description||'')}</td>
      <td class="text-nowrap">
        <button class="btn btn-sm btn-outline-primary py-0 me-1 d-edit" data-id="${d.id}"><i class="bi bi-pencil"></i> Edit</button>
        <button class="btn btn-sm btn-outline-danger py-0 d-del" data-id="${d.id}"><i class="bi bi-trash"></i></button>
      </td></tr>`).join('')}</tbody></table></div>`;
    root.querySelectorAll('.d-edit').forEach(b => b.onclick = () => {
      const d = depts.find(x => x.id === Number(b.dataset.id));
      CC_UI.openModal('Edit Department', `<form id="de" class="d-grid gap-2">
        <div><label class="form-label small">Code *</label><input name="code" class="form-control" value="${esc(d.code)}" required></div>
        <div><label class="form-label small">Department Name *</label><input name="name" class="form-control" value="${esc(d.name)}" required></div>
        <div><label class="form-label small">Head of Department</label><input name="headOfDepartment" class="form-control" value="${esc(d.headOfDepartment||'')}"></div>
        <div><label class="form-label small">Description</label><textarea name="description" class="form-control" rows="2">${esc(d.description||'')}</textarea></div>
        <button class="btn btn-cc-primary mt-2">Save Changes</button></form>`, (m, close) => {
        m.querySelector('#de').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.put(`/admin/departments/${d.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Department updated!','success'); close(); renderDepartments(); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    });
    root.querySelectorAll('.d-del').forEach(b => b.onclick = async () => {
      if (!await CC_UI.confirmDialog('Delete Department', 'Delete this department? (Must not be referenced by courses/students.)')) return;
      try { await CC_API.del(`/admin/departments/${b.dataset.id}`); CC_UI.toast('Deleted','success'); renderDepartments(); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    });
    document.getElementById('d-new').onclick = () => CC_UI.openModal('New Department', `<form id="df" class="d-grid gap-2">
      <input name="code" class="form-control" placeholder="Code (e.g. IT)" required>
      <input name="name" class="form-control" placeholder="Department Name" required>
      <input name="headOfDepartment" class="form-control" placeholder="Head of Department">
      <textarea name="description" class="form-control" placeholder="Description"></textarea>
      <button class="btn btn-cc-primary">Save</button></form>`, (m, close) => {
      m.querySelector('#df').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.post('/admin/departments', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Saved','success'); close(); renderDepartments(); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
  }

  async function renderCourses() {
    const [courses, depts] = await Promise.all([CC_API.get('/courses'), CC_API.get('/departments')]);
    root.innerHTML = `<div class="d-flex justify-content-between mb-3"><h5 class="fw-bold mb-0">Courses</h5><button id="c-new" class="btn btn-cc-primary btn-sm">+ Add Course</button></div>
      <div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>Code</th><th>Name</th><th>Department</th><th>Duration</th><th>Semesters</th><th>Action</th></tr></thead>
      <tbody>${courses.map(c=>`<tr><td>${CC_UI.badge(c.code,'info')}</td><td class="fw-semibold">${esc(c.name)}</td><td>${esc(c.departmentName)}</td><td>${c.durationYears} yrs</td><td>${c.totalSemesters}</td>
      <td class="text-nowrap">
        <button class="btn btn-sm btn-outline-primary py-0 me-1 c-edit" data-id="${c.id}"><i class="bi bi-pencil"></i> Edit</button>
        <button class="btn btn-sm btn-outline-danger py-0 c-del" data-id="${c.id}"><i class="bi bi-trash"></i></button>
      </td></tr>`).join('')}</tbody></table></div>`;
    root.querySelectorAll('.c-edit').forEach(b => b.onclick = () => {
      const c = courses.find(x => x.id === Number(b.dataset.id));
      CC_UI.openModal('Edit Course', `<form id="ce" class="row g-2">
        <div class="col-4"><label class="form-label small">Code *</label><input name="code" class="form-control" value="${esc(c.code)}" required></div>
        <div class="col-8"><label class="form-label small">Course Name *</label><input name="name" class="form-control" value="${esc(c.name)}" required></div>
        <div class="col-12"><label class="form-label small">Department</label><select name="departmentId" class="form-select">${depts.map(d=>`<option value="${d.id}" ${c.departmentId===d.id?'selected':''}>${esc(d.name)}</option>`).join('')}</select></div>
        <div class="col-6"><label class="form-label small">Duration (Years)</label><input type="number" name="durationYears" class="form-control" value="${c.durationYears}"></div>
        <div class="col-6"><label class="form-label small">Total Semesters</label><input type="number" name="totalSemesters" class="form-control" value="${c.totalSemesters}"></div>
        <div class="col-12"><label class="form-label small">Description</label><textarea name="description" class="form-control" rows="2">${esc(c.description||'')}</textarea></div>
        <div class="col-12"><button class="btn btn-cc-primary w-100 mt-2">Save Changes</button></div></form>`, (m, close) => {
        m.querySelector('#ce').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.put(`/admin/courses/${c.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Course updated!','success'); close(); renderCourses(); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    });
    root.querySelectorAll('.c-del').forEach(b => b.onclick = async () => {
      if (!await CC_UI.confirmDialog('Delete Course', 'Delete this course?')) return;
      try { await CC_API.del(`/admin/courses/${b.dataset.id}`); CC_UI.toast('Deleted','success'); renderCourses(); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    });
    document.getElementById('c-new').onclick = () => CC_UI.openModal('New Course', `<form id="cf" class="d-grid gap-2">
      <input name="code" class="form-control" placeholder="Code" required><input name="name" class="form-control" placeholder="Name" required>
      <select name="departmentId" class="form-select">${depts.map(d=>`<option value="${d.id}">${esc(d.name)}</option>`).join('')}</select>
      <div class="row g-2"><div class="col-6"><input type="number" name="durationYears" class="form-control" value="4" placeholder="Years"></div><div class="col-6"><input type="number" name="totalSemesters" class="form-control" value="8" placeholder="Semesters"></div></div>
      <textarea name="description" class="form-control" placeholder="Description"></textarea>
      <button class="btn btn-cc-primary">Save</button></form>`, (m, close) => {
      m.querySelector('#cf').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.post('/admin/courses', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Saved','success'); close(); renderCourses(); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
  }

  async function renderSubjects() {
    const [subs, depts, facRes, classes] = await Promise.all([CC_API.get('/admin/subjects'), CC_API.get('/departments'), CC_API.get('/admin/faculty?size=50'), CC_API.get('/classes')]);
    root.innerHTML = `<div class="d-flex justify-content-between mb-3"><h5 class="fw-bold mb-0">Subjects</h5><button id="sb-new" class="btn btn-cc-primary btn-sm">+ Add Subject</button></div>
      <div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>Code</th><th>Name</th><th>Class</th><th>Faculty</th><th>Sem / Credits</th><th>Min Att.</th><th>Action</th></tr></thead>
      <tbody>${subs.map(s=>`<tr><td>${CC_UI.badge(s.code,'info')}</td><td class="fw-semibold">${esc(s.name)}</td><td class="small">${esc(s.className||'-')}</td><td class="small">${esc(s.facultyName)}</td><td class="small">Sem ${s.semester} / ${s.credits} cr</td><td>${s.minAttendancePercentage}%</td>
      <td class="text-nowrap">
        <button class="btn btn-sm btn-outline-primary py-0 me-1 sb-edit" data-id="${s.id}"><i class="bi bi-pencil"></i> Edit</button>
        <button class="btn btn-sm btn-outline-danger py-0 sb-del" data-id="${s.id}"><i class="bi bi-trash"></i></button>
      </td></tr>`).join('')}</tbody></table></div>`;
    root.querySelectorAll('.sb-edit').forEach(b => b.onclick = () => {
      const s = subs.find(x => x.id === Number(b.dataset.id));
      CC_UI.openModal('Edit Subject', `<form id="sbe" class="row g-2">
        <div class="col-4"><label class="form-label small">Code *</label><input name="code" class="form-control" value="${esc(s.code)}" required></div>
        <div class="col-8"><label class="form-label small">Subject Name *</label><input name="name" class="form-control" value="${esc(s.name)}" required></div>
        <div class="col-6"><label class="form-label small">Department</label><select name="departmentId" class="form-select">${depts.map(d=>`<option value="${d.id}" ${s.departmentId===d.id?'selected':''}>${esc(d.name)}</option>`).join('')}</select></div>
        <div class="col-6"><label class="form-label small">Class</label><select name="classId" class="form-select"><option value="">—</option>${classes.map(c=>`<option value="${c.id}" ${s.classId===c.id?'selected':''}>${esc(c.name)}</option>`).join('')}</select></div>
        <div class="col-6"><label class="form-label small">Assigned Faculty</label><select name="facultyId" class="form-select"><option value="">Unassigned</option>${facRes.content.map(f=>`<option value="${f.id}" ${s.facultyId===f.id?'selected':''}>${esc(f.fullName)}</option>`).join('')}</select></div>
        <div class="col-2"><label class="form-label small">Sem</label><input type="number" name="semester" class="form-control" value="${s.semester}"></div>
        <div class="col-2"><label class="form-label small">Credits</label><input type="number" name="credits" class="form-control" value="${s.credits}"></div>
        <div class="col-2"><label class="form-label small">Min %</label><input type="number" name="minAttendancePercentage" class="form-control" value="${s.minAttendancePercentage}"></div>
        <div class="col-12"><label class="form-label small">Description</label><textarea name="description" class="form-control" rows="2">${esc(s.description||'')}</textarea></div>
        <div class="col-12"><button class="btn btn-cc-primary w-100 mt-2">Save Changes</button></div></form>`, (m, close) => {
        m.querySelector('#sbe').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.put(`/admin/subjects/${s.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Subject updated!','success'); close(); renderSubjects(); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    });
    root.querySelectorAll('.sb-del').forEach(b => b.onclick = async () => {
      if (!await CC_UI.confirmDialog('Delete Subject', 'Delete this subject and related records?')) return;
      try { await CC_API.del(`/admin/subjects/${b.dataset.id}`); CC_UI.toast('Deleted','success'); renderSubjects(); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    });
    document.getElementById('sb-new').onclick = () => CC_UI.openModal('Add Subject', `<form id="sbf" class="row g-2">
      <div class="col-4"><input name="code" class="form-control" placeholder="CS601" required></div>
      <div class="col-8"><input name="name" class="form-control" placeholder="Subject Name" required></div>
      <div class="col-6"><select name="departmentId" class="form-select">${depts.map(d=>`<option value="${d.id}">${esc(d.name)}</option>`).join('')}</select></div>
      <div class="col-6"><select name="classId" class="form-select">${classes.map(c=>`<option value="${c.id}">${esc(c.name)}</option>`).join('')}</select></div>
      <div class="col-6"><select name="facultyId" class="form-select">${facRes.content.map(f=>`<option value="${f.id}">${esc(f.fullName)}</option>`).join('')}</select></div>
      <div class="col-3"><input type="number" name="semester" class="form-control" value="5"></div>
      <div class="col-3"><input type="number" name="credits" class="form-control" value="4"></div>
      <div class="col-12"><button class="btn btn-cc-primary w-100 mt-2">Save Subject</button></div></form>`, (m, close) => {
      m.querySelector('#sbf').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.post('/admin/subjects', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Saved','success'); close(); renderSubjects(); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
  }

  async function renderClasses() {
    const [classes, courses] = await Promise.all([CC_API.get('/classes'), CC_API.get('/courses')]);
    root.innerHTML = `<div class="d-flex justify-content-between mb-3"><h5 class="fw-bold mb-0">Classes</h5><button id="cl-new" class="btn btn-cc-primary btn-sm">+ Add Class</button></div>
      <div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>Name</th><th>Course</th><th>Year</th><th>Semester</th><th>Room</th><th>Action</th></tr></thead>
      <tbody>${classes.map(c=>`<tr><td class="fw-semibold">${esc(c.name)}</td><td>${esc(c.courseName)}</td><td>${esc(c.academicYear)}</td><td>${c.semester}</td><td>${esc(c.classroom||'-')}</td>
      <td class="text-nowrap">
        <button class="btn btn-sm btn-outline-primary py-0 me-1 cl-edit" data-id="${c.id}"><i class="bi bi-pencil"></i> Edit</button>
        <button class="btn btn-sm btn-outline-danger py-0 cl-del" data-id="${c.id}"><i class="bi bi-trash"></i></button>
      </td></tr>`).join('')}</tbody></table></div>`;
    root.querySelectorAll('.cl-edit').forEach(b => b.onclick = () => {
      const c = classes.find(x => x.id === Number(b.dataset.id));
      CC_UI.openModal('Edit Class', `<form id="cle" class="d-grid gap-2">
        <div><label class="form-label small">Class Name *</label><input name="name" class="form-control" value="${esc(c.name)}" required></div>
        <div><label class="form-label small">Course</label><select name="courseId" class="form-select">${courses.map(cr=>`<option value="${cr.id}" ${c.courseId===cr.id?'selected':''}>${esc(cr.name)}</option>`).join('')}</select></div>
        <div class="row g-2">
          <div class="col-4"><label class="form-label small">Academic Year</label><input name="academicYear" class="form-control" value="${esc(c.academicYear)}" required></div>
          <div class="col-4"><label class="form-label small">Semester</label><input type="number" name="semester" class="form-control" value="${c.semester}" required></div>
          <div class="col-4"><label class="form-label small">Section</label><input name="section" class="form-control" value="${esc(c.section||'')}"></div>
        </div>
        <div><label class="form-label small">Classroom</label><input name="classroom" class="form-control" value="${esc(c.classroom||'')}"></div>
        <button class="btn btn-cc-primary mt-2">Save Changes</button></form>`, (m, close) => {
        m.querySelector('#cle').onsubmit = async (e) => {
          e.preventDefault();
          try { await CC_API.put(`/admin/classes/${c.id}`, Object.fromEntries(new FormData(e.target))); CC_UI.toast('Class updated!','success'); close(); renderClasses(); }
          catch (err) { CC_UI.toast(err.message, 'error'); }
        };
      });
    });
    root.querySelectorAll('.cl-del').forEach(b => b.onclick = async () => {
      if (!await CC_UI.confirmDialog('Delete Class', 'Delete this class?')) return;
      try { await CC_API.del(`/admin/classes/${b.dataset.id}`); CC_UI.toast('Deleted','success'); renderClasses(); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    });
    document.getElementById('cl-new').onclick = () => CC_UI.openModal('New Class', `<form id="clf" class="d-grid gap-2">
      <input name="name" class="form-control" placeholder="CSE Sem 6 - Div A" required>
      <select name="courseId" class="form-select">${courses.map(c=>`<option value="${c.id}">${esc(c.name)}</option>`).join('')}</select>
      <div class="row g-2"><div class="col-4"><input name="academicYear" class="form-control" value="2026-27"></div><div class="col-4"><input type="number" name="semester" class="form-control" value="6"></div><div class="col-4"><input name="section" class="form-control" value="A"></div></div>
      <input name="classroom" class="form-control" placeholder="Room 302"><button class="btn btn-cc-primary">Save</button></form>`, (m, close) => {
      m.querySelector('#clf').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.post('/admin/classes', Object.fromEntries(new FormData(e.target))); CC_UI.toast('Saved','success'); close(); renderClasses(); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
  }

  async function renderModeration() {
    const reports = await CC_API.get('/admin/reports');
    root.innerHTML = `<h5 class="fw-bold mb-3">Content & Marketplace Moderation Queue</h5>
      <div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>Type</th><th>Target ID</th><th>Reporter</th><th>Reason</th><th>Status</th><th>Action</th></tr></thead>
      <tbody>${reports.length ? reports.map(r=>`<tr><td>${CC_UI.badge(r.targetType,'info')}</td><td>#${r.targetId}</td><td>${esc(r.reporterName)}</td><td class="small">${esc(r.reason)}</td><td>${CC_UI.statusBadge(r.status)}</td>
      <td>${r.status==='OPEN' ? `<button class="btn btn-sm btn-danger py-0 rep-act" data-id="${r.id}" data-rem="true">Remove Item</button> <button class="btn btn-sm btn-outline-secondary py-0 rep-act" data-id="${r.id}" data-rem="false">Dismiss</button>` : '-'}</td></tr>`).join('') : `<tr><td colspan="6">${CC_UI.empty('bi-shield-check','No pending reports')}</td></tr>`}</tbody></table></div>`;
    root.querySelectorAll('.rep-act').forEach(b => b.onclick = async () => {
      const rem = b.dataset.rem === 'true';
      await CC_API.patch(`/admin/reports/${b.dataset.id}`, { status: rem ? 'RESOLVED' : 'DISMISSED', removeTarget: rem, resolutionNote: rem ? 'Removed by admin' : 'Dismissed' });
      CC_UI.toast('Report processed', 'success'); renderModeration();
    });
  }

  async function renderAdminSettings() {
    const list = await CC_API.get('/admin/settings');
    root.innerHTML = `<div class="cc-card mb-4"><h5 class="fw-bold mb-3">Platform Settings</h5>
      <table class="table cc-table"><thead><tr><th>Key</th><th>Value</th><th>Description</th><th>Save</th></tr></thead>
      <tbody>${list.map(s=>`<tr><td><code>${esc(s.settingKey)}</code></td><td><input class="form-control form-control-sm set-val" data-key="${esc(s.settingKey)}" value="${esc(s.settingValue)}"></td><td class="small text-muted">${esc(s.description||'')}</td>
      <td><button class="btn btn-sm btn-cc-primary py-0 set-save" data-key="${esc(s.settingKey)}">Save</button></td></tr>`).join('')}</tbody></table></div>`;
    root.querySelectorAll('.set-save').forEach(b => b.onclick = async () => {
      const val = root.querySelector(`.set-val[data-key="${b.dataset.key}"]`).value;
      await CC_API.put('/admin/settings', { settingKey: b.dataset.key, settingValue: val });
      CC_UI.toast('Setting saved!', 'success');
    });
    const pwWrap = document.createElement('div'); root.appendChild(pwWrap); CC_TOOLS.renderSettings(pwWrap);
  }

  async function renderAuditLogs() {
    const res = await CC_API.get('/admin/audit-logs?size=40');
    root.innerHTML = `<h5 class="fw-bold mb-3">System Audit Logs</h5><div class="cc-table-wrap"><table class="table cc-table"><thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th><th>Details</th></tr></thead>
      <tbody>${res.content.map(a=>`<tr><td class="small">${CC_UI.fmtDateTime(a.createdAt)}</td><td class="small">${esc(a.actorEmail||'system')}</td><td>${CC_UI.badge(a.action,'info')}</td><td class="small">${esc(a.entityType||'')} #${esc(a.entityId||'')}</td><td class="small text-muted">${esc(a.details||'')}</td></tr>`).join('')}</tbody></table></div>`;
  }

  async function navigate(sec) {
    if (sec === 'logout') return CC_AUTH.logout();
    sb.classList.remove('open'); bd.classList.remove('show');
    nav.querySelectorAll('.cc-sidebar-link').forEach(b => b.classList.toggle('active', b.dataset.nav === sec));
    const item = MENU.flatMap(g=>g.items).find(i=>i.id===sec);
    titleEl.textContent = item ? item.label : 'Dashboard';
    try {
      switch (sec) {
        case 'dashboard': case 'reports': return await renderOverview();
        case 'students': return await renderStudents();
        case 'faculty': return await renderFaculty();
        case 'departments': return await renderDepartments();
        case 'courses': return await renderCourses();
        case 'subjects': return await renderSubjects();
        case 'classes': return await renderClasses();
        case 'timetable': return await CC_ACADEMIC.renderTimetable(root, true);
        case 'attendance': return await CC_ACADEMIC.renderFacultyAttendance(root, true);
        case 'materials': return await CC_ACADEMIC.renderMaterials(root, true);
        case 'assignments': return await CC_ACADEMIC.renderAssignments(root, 'ADMIN');
        case 'announcements': return await CC_CAMPUS.renderAnnouncements(root, true, true);
        case 'events': return await CC_CAMPUS.renderEvents(root, true);
        case 'community-mod': case 'marketplace-mod': return await renderModeration();
        case 'lostfound': return await CC_COMMUNITY.renderLostFound(root, true);
        case 'map': return await CC_CAMPUS.renderCampusMap(root, true);
        case 'library': return await CC_CAMPUS.renderLibrary(root, true);
        case 'placements': return await CC_CAMPUS.renderPlacements(root, 'ADMIN');
        case 'complaints': return await CC_TOOLS.renderComplaints(root, true);
        case 'settings': return await renderAdminSettings();
        case 'audit': return await renderAuditLogs();
      }
    } catch (err) { CC_UI.toast(err.message, 'error'); }
  }
  nav.querySelectorAll('[data-nav]').forEach(b => b.onclick = () => navigate(b.dataset.nav));
  navigate('dashboard');
})();
