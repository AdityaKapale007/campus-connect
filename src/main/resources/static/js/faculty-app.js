(async () => {
  const esc = CC_UI.esc;
  const user = await CC_AUTH.requireRole('FACULTY');
  if (!user) return;
  document.getElementById('topUserName').textContent = user.fullName;
  document.getElementById('topUserMeta').textContent = user.faculty ? `${user.faculty.employeeId} · ${user.faculty.designation||''}` : 'FACULTY';

  const MENU = [
    { group: 'Overview', items: [
      { id: 'dashboard', label: 'Dashboard', icon: 'bi-grid-1x2-fill' },
      { id: 'profile', label: 'My Profile', icon: 'bi-person-badge' },
      { id: 'subjects', label: 'My Subjects', icon: 'bi-book' }
    ]},
    { group: 'Teaching', items: [
      { id: 'attendance', label: 'Attendance Management', icon: 'bi-calendar2-check' },
      { id: 'materials', label: 'Study Materials', icon: 'bi-cloud-arrow-up' },
      { id: 'assignments', label: 'Assignment Management', icon: 'bi-journal-plus' },
      { id: 'submissions', label: 'Student Submissions', icon: 'bi-inbox' },
      { id: 'evaluation', label: 'Marks and Evaluation', icon: 'bi-clipboard-data' },
      { id: 'timetable', label: 'Timetable', icon: 'bi-calendar-week' }
    ]},
    { group: 'Campus & Queries', items: [
      { id: 'announcements', label: 'Announcements', icon: 'bi-megaphone' },
      { id: 'events', label: 'Events', icon: 'bi-calendar-event' },
      { id: 'queries', label: 'Student Queries', icon: 'bi-chat-dots' },
      { id: 'messages', label: 'Messages', icon: 'bi-envelope' },
      { id: 'settings', label: 'Settings', icon: 'bi-gear' },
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
    const d = await CC_API.get('/dashboard/faculty');
    root.innerHTML = `
      <div class="row g-3 mb-4">
        <div class="col-md-4"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-primary bg-opacity-10 text-primary"><i class="bi bi-book"></i></div><div><div class="cc-kpi-val">${d.assignedSubjectsCount}</div><div class="cc-kpi-lbl">Assigned Subjects</div></div></div></div>
        <div class="col-md-4"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-success bg-opacity-10 text-success"><i class="bi bi-people"></i></div><div><div class="cc-kpi-val">${d.totalStudents}</div><div class="cc-kpi-lbl">Enrolled Students</div></div></div></div>
        <div class="col-md-4"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-warning bg-opacity-10 text-warning"><i class="bi bi-inbox"></i></div><div><div class="cc-kpi-val">${d.pendingSubmissions}</div><div class="cc-kpi-lbl">Pending Reviews</div></div></div></div>
      </div>
      <div class="row g-4">
        <div class="col-lg-7"><div class="cc-table-wrap"><div class="p-3 border-bottom fw-bold">My Subjects & Attendance Summary</div>
          <table class="table cc-table"><thead><tr><th>Subject</th><th>Class</th><th>Students</th><th>Avg Att.</th></tr></thead>
          <tbody>${d.subjects.map(s=>`<tr><td><strong>${esc(s.code)}</strong> — ${esc(s.name)}</td><td class="small">${esc(s.className||'-')}</td><td>${s.enrolledCount}</td><td>${CC_UI.badge(s.avgAttendance+'%', s.avgAttendance<75?'danger':'success')}</td></tr>`).join('')}</tbody></table></div></div>
        <div class="col-lg-5"><div class="cc-card h-100"><h6 class="fw-bold mb-3">Upcoming Classes Today</h6>
          ${d.todayClasses.length ? d.todayClasses.map(t=>`<div class="p-2 mb-2 rounded bg-light border small"><strong>${esc(t.subjectCode)}</strong> · ${esc(t.startTime.slice(0,5))}-${esc(t.endTime.slice(0,5))} · ${esc(t.room)}</div>`).join('') : '<div class="small text-muted">No classes scheduled today.</div>'}
        </div></div>
      </div>`;
  }

  async function renderSubjects() {
    const subs = await CC_API.get('/academic/subjects');
    root.innerHTML = `<div class="row g-3">${subs.map(s=>`<div class="col-md-6"><div class="cc-card">
      <div class="d-flex justify-content-between mb-2">${CC_UI.badge(s.code,'info')} ${CC_UI.badge('Sem '+s.semester,'teal')}</div>
      <h6 class="fw-bold">${esc(s.name)}</h6><div class="small text-muted">${esc(s.departmentName)} · ${esc(s.className||'')} · ${s.credits} credits</div>
    </div></div>`).join('')}</div>`;
  }

  async function navigate(sec) {
    if (sec === 'logout') return CC_AUTH.logout();
    sb.classList.remove('open'); bd.classList.remove('show');
    nav.querySelectorAll('.cc-sidebar-link').forEach(b => b.classList.toggle('active', b.dataset.nav === sec));
    const item = MENU.flatMap(g=>g.items).find(i=>i.id===sec);
    titleEl.textContent = item ? item.label : 'Dashboard';
    try {
      switch (sec) {
        case 'dashboard': return await renderOverview();
        case 'profile': return await CC_TOOLS.renderProfile(root);
        case 'subjects': return await renderSubjects();
        case 'attendance': return await CC_ACADEMIC.renderFacultyAttendance(root, false);
        case 'materials': return await CC_ACADEMIC.renderMaterials(root, true);
        case 'assignments': case 'submissions': return await CC_ACADEMIC.renderAssignments(root, 'FACULTY');
        case 'evaluation': return await CC_ACADEMIC.renderExams(root, true);
        case 'timetable': return await CC_ACADEMIC.renderTimetable(root, true);
        case 'announcements': return await CC_CAMPUS.renderAnnouncements(root, true, false);
        case 'events': return await CC_CAMPUS.renderEvents(root, true);
        case 'queries': case 'messages': return await CC_TOOLS.renderMessages(root);
        case 'settings': return CC_TOOLS.renderSettings(root);
      }
    } catch (err) { CC_UI.toast(err.message, 'error'); }
  }
  nav.querySelectorAll('[data-nav]').forEach(b => b.onclick = () => navigate(b.dataset.nav));
  navigate('dashboard');
})();
