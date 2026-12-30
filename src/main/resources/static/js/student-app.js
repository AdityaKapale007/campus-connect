(async () => {
  const esc = CC_UI.esc;
  const user = await CC_AUTH.requireRole('STUDENT');
  if (!user) return;
  document.getElementById('topUserName').textContent = user.fullName;
  document.getElementById('topUserMeta').textContent = user.student ? `${user.student.rollNumber} · Sem ${user.student.currentSemester}` : 'STUDENT';

  const MENU = [
    { group: 'Overview', items: [
      { id: 'dashboard', label: 'Dashboard', icon: 'bi-grid-1x2-fill' },
      { id: 'profile', label: 'My Profile', icon: 'bi-person-badge' }
    ]},
    { group: 'Academics', items: [
      { id: 'attendance', label: 'Attendance', icon: 'bi-calendar2-check' },
      { id: 'timetable', label: 'Timetable', icon: 'bi-calendar-week' },
      { id: 'materials', label: 'Study Materials', icon: 'bi-folder2-open' },
      { id: 'assignments', label: 'Assignments', icon: 'bi-journal-text' },
      { id: 'exams', label: 'Examinations', icon: 'bi-clipboard-check' }
    ]},
    { group: 'Campus Life', items: [
      { id: 'announcements', label: 'Announcements', icon: 'bi-megaphone' },
      { id: 'events', label: 'Events', icon: 'bi-calendar-event' },
      { id: 'community', label: 'Student Community', icon: 'bi-people' },
      { id: 'marketplace', label: 'Marketplace', icon: 'bi-bag' },
      { id: 'lostfound', label: 'Lost and Found', icon: 'bi-search' },
      { id: 'map', label: 'Campus Map', icon: 'bi-map' },
      { id: 'clubs', label: 'Clubs and Sports', icon: 'bi-trophy' },
      { id: 'library', label: 'Library', icon: 'bi-book' },
      { id: 'placements', label: 'Placements', icon: 'bi-briefcase' }
    ]},
    { group: 'Tools & Account', items: [
      { id: 'ai', label: 'AI Assistant', icon: 'bi-robot' },
      { id: 'messages', label: 'Messages', icon: 'bi-chat-dots' },
      { id: 'notifications', label: 'Notifications', icon: 'bi-bell' },
      { id: 'support', label: 'Help and Support', icon: 'bi-life-preserver' },
      { id: 'settings', label: 'Settings', icon: 'bi-gear' },
      { id: 'logout', label: 'Logout', icon: 'bi-box-arrow-right' }
    ]}
  ];

  const nav = document.getElementById('sidebarNav');
  nav.innerHTML = MENU.map(g => `<div class="cc-nav-section-label">${g.group}</div>` +
    g.items.map(i => `<button class="cc-sidebar-link" data-nav="${i.id}"><i class="bi ${i.icon}"></i><span>${i.label}</span></button>`).join('')).join('');

  const root = document.getElementById('viewRoot');
  const titleEl = document.getElementById('pageTitle');
  const sb = document.getElementById('sidebar'), bd = document.getElementById('sidebarBackdrop');
  document.getElementById('openSidebar').onclick = () => { sb.classList.add('open'); bd.classList.add('show'); };
  document.getElementById('closeSidebar').onclick = bd.onclick = () => { sb.classList.remove('open'); bd.classList.remove('show'); };
  document.getElementById('topNotifBtn').onclick = () => navigate('notifications');

  async function renderOverview() {
    CC_UI.loading(root);
    const d = await CC_API.get('/dashboard/student');
    const att = d.attendance;
    const badge = document.getElementById('topNotifBadge');
    if (d.unreadNotifications > 0) { badge.textContent = d.unreadNotifications; badge.classList.remove('d-none'); } else badge.classList.add('d-none');

    root.innerHTML = `
      <div class="cc-card mb-4 text-white border-0" style="background:linear-gradient(135deg,#0B1F3A,#1D4ED8);">
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-3">
          <div>
            <h4 class="fw-bold mb-1">Welcome back, ${esc(d.student.fullName)}!</h4>
            <div class="small opacity-85">${esc(d.student.rollNumber)} · ${esc(d.student.departmentName||'')} · ${esc(d.student.className||'')}</div>
          </div>
          <div class="d-flex flex-wrap gap-2">
            <button class="btn btn-light btn-sm fw-semibold" onclick="CC_NAV('attendance')"><i class="bi bi-calculator me-1"></i>Attendance Calc</button>
            <button class="btn btn-cc-teal btn-sm" onclick="CC_NAV('assignments')"><i class="bi bi-journal-text me-1"></i>Assignments</button>
            <button class="btn btn-outline-light btn-sm" onclick="CC_NAV('events')"><i class="bi bi-qr-code me-1"></i>Events</button>
          </div>
        </div>
      </div>

      <div class="row g-3 mb-4">
        <div class="col-6 col-xl-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-primary bg-opacity-10 text-primary"><i class="bi bi-calendar2-check"></i></div><div><div class="cc-kpi-val">${att.overallPercentage}%</div><div class="cc-kpi-lbl">Overall Attendance</div></div></div></div>
        <div class="col-6 col-xl-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-warning bg-opacity-10 text-warning"><i class="bi bi-hourglass-split"></i></div><div><div class="cc-kpi-val">${d.pendingAssignments.length}</div><div class="cc-kpi-lbl">Pending Assignments</div></div></div></div>
        <div class="col-6 col-xl-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-success bg-opacity-10 text-success"><i class="bi bi-award"></i></div><div><div class="cc-kpi-val">${d.student.cgpa}</div><div class="cc-kpi-lbl">Current CGPA</div></div></div></div>
        <div class="col-6 col-xl-3"><div class="cc-kpi-card"><div class="cc-kpi-icon bg-info bg-opacity-10 text-info"><i class="bi bi-bell"></i></div><div><div class="cc-kpi-val">${d.unreadNotifications}</div><div class="cc-kpi-lbl">Unread Alerts</div></div></div></div>
      </div>

      <div class="row g-4 mb-4">
        <div class="col-lg-6"><div class="cc-card h-100"><h6 class="fw-bold mb-3">Attendance Overview by Subject</h6><canvas id="ov-att-chart" height="150"></canvas></div></div>
        <div class="col-lg-6"><div class="cc-card h-100"><h6 class="fw-bold mb-3">Recent Assignment Scores (%)</h6><canvas id="ov-perf-chart" height="150"></canvas></div></div>
      </div>

      <div class="row g-4">
        <div class="col-lg-6"><div class="cc-card h-100">
          <div class="d-flex justify-content-between mb-3"><h6 class="fw-bold mb-0">Today's Timetable</h6><button class="btn btn-sm btn-link p-0" onclick="CC_NAV('timetable')">Full Week →</button></div>
          ${d.todayTimetable.length ? d.todayTimetable.map(t=>`<div class="p-2 mb-2 bg-light rounded border d-flex justify-content-between align-items-center small"><div><strong>${esc(t.subjectCode)}</strong> — ${esc(t.subjectName)}<br><span class="text-muted">${esc(t.room)} · ${esc(t.facultyName)}</span></div>${CC_UI.badge(t.startTime.slice(0,5)+'-'+t.endTime.slice(0,5),'info')}</div>`).join('') : '<div class="small text-muted">No classes scheduled for today.</div>'}
        </div></div>
        <div class="col-lg-6"><div class="cc-card h-100">
          <div class="d-flex justify-content-between mb-3"><h6 class="fw-bold mb-0">Latest Announcements</h6><button class="btn btn-sm btn-link p-0" onclick="CC_NAV('announcements')">View All →</button></div>
          ${d.latestAnnouncements.map(a=>`<div class="p-2 border-bottom small"><div class="fw-semibold">${esc(a.title)}</div><div class="text-muted" style="font-size:.76rem;">${CC_UI.badge(a.category,'muted')} · ${CC_UI.fmtDate(a.createdAt)}</div></div>`).join('')}
        </div></div>
      </div>`;

    if (window.Chart && att.subjects.length) {
      new Chart(document.getElementById('ov-att-chart'), {
        type: 'bar',
        data: { labels: att.subjects.map(s=>s.subjectCode), datasets: [{ label: '%', data: att.subjects.map(s=>s.percentage), backgroundColor: att.subjects.map(s=>s.shortage?'#DC2626':'#0D9488'), borderRadius: 6 }] },
        options: { scales: { y: { beginAtZero: true, max: 100 } }, plugins: { legend: { display: false } } }
      });
    }
    if (window.Chart && d.performance.length) {
      new Chart(document.getElementById('ov-perf-chart'), {
        type: 'line',
        data: { labels: d.performance.map(p=>p.subjectCode), datasets: [{ label: 'Score %', data: d.performance.map(p=>p.scorePct), borderColor: '#1D4ED8', tension: 0.3, fill: true, backgroundColor: 'rgba(29,78,216,0.1)' }] },
        options: { scales: { y: { beginAtZero: true, max: 100 } } }
      });
    } else {
      const pc = document.getElementById('ov-perf-chart');
      if (pc) pc.parentElement.innerHTML += '<div class="small text-muted text-center mt-2">Graded assignment scores will appear here.</div>';
    }
  }

  async function navigate(section) {
    if (section === 'logout') return CC_AUTH.logout();
    sb.classList.remove('open'); bd.classList.remove('show');
    nav.querySelectorAll('.cc-sidebar-link').forEach(b => b.classList.toggle('active', b.dataset.nav === section));
    const item = MENU.flatMap(g=>g.items).find(i=>i.id===section);
    titleEl.textContent = item ? item.label : 'Dashboard';
    try {
      switch (section) {
        case 'dashboard': return await renderOverview();
        case 'profile': return await CC_TOOLS.renderProfile(root);
        case 'attendance': return await CC_ACADEMIC.renderStudentAttendance(root);
        case 'timetable': return await CC_ACADEMIC.renderTimetable(root, false);
        case 'materials': return await CC_ACADEMIC.renderMaterials(root, false);
        case 'assignments': return await CC_ACADEMIC.renderAssignments(root, 'STUDENT');
        case 'exams': return await CC_ACADEMIC.renderExams(root, false);
        case 'announcements': return await CC_CAMPUS.renderAnnouncements(root, false, false);
        case 'events': return await CC_CAMPUS.renderEvents(root, false);
        case 'community': return await CC_COMMUNITY.renderCommunity(root);
        case 'marketplace': return await CC_COMMUNITY.renderMarketplace(root);
        case 'lostfound': return await CC_COMMUNITY.renderLostFound(root, false);
        case 'map': return await CC_CAMPUS.renderCampusMap(root, false);
        case 'clubs': return await CC_CAMPUS.renderClubsSports(root);
        case 'library': return await CC_CAMPUS.renderLibrary(root, false);
        case 'placements': return await CC_CAMPUS.renderPlacements(root, 'STUDENT');
        case 'ai': return await CC_TOOLS.renderAiAssistant(root);
        case 'messages': return await CC_TOOLS.renderMessages(root);
        case 'notifications': return await CC_TOOLS.renderNotifications(root);
        case 'support': return await CC_TOOLS.renderComplaints(root, false);
        case 'settings': return CC_TOOLS.renderSettings(root);
      }
    } catch (err) {
      CC_UI.toast(err.message, 'error');
      root.innerHTML = `<div class="alert alert-danger">${esc(err.message)}</div>`;
    }
  }
  window.CC_NAV = navigate;
  nav.querySelectorAll('[data-nav]').forEach(b => b.onclick = () => navigate(b.dataset.nav));
  navigate('dashboard');
})();
