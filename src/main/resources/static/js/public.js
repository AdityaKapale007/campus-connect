document.addEventListener('DOMContentLoaded', async () => {
  // Load live database stats for home page if present
  const statsGrid = document.getElementById('cc-live-stats');
  if (statsGrid) {
    try {
      const s = await CC_API.get('/public/stats');
      const map = {
        'stat-students': s.students,
        'stat-faculty': s.faculty,
        'stat-departments': s.departments,
        'stat-materials': s.studyMaterials,
        'stat-events': s.events,
        'stat-books': s.books
      };
      Object.entries(map).forEach(([id, val]) => {
        const el = document.getElementById(id);
        if (el) el.textContent = val;
      });
      const note = document.getElementById('cc-demo-note');
      if (note) {
        note.textContent = s.demoData
          ? 'Live counts from the running CampusConnect database (includes clearly labeled demonstration records).'
          : 'Live counts directly from the CampusConnect database.';
      }
    } catch {
      const note = document.getElementById('cc-demo-note');
      if (note) note.textContent = 'Connect the backend server to display live database statistics.';
    }
  }

  // Contact form handler
  const contactForm = document.getElementById('cc-contact-form');
  if (contactForm) {
    contactForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const btn = contactForm.querySelector('button[type="submit"]');
      btn.disabled = true;
      try {
        const body = Object.fromEntries(new FormData(contactForm).entries());
        await CC_API.post('/public/contact', body);
        CC_UI.toast('Message sent successfully! Our team will get back to you soon.', 'success');
        contactForm.reset();
      } catch (err) {
        CC_UI.toast(err.message, 'error');
      } finally {
        btn.disabled = false;
      }
    });
  }
});
