/**
 * Reusable Community Modules: Student Community (Posts/Polls/Likes/Comments/Reports),
 * Marketplace (Sell/Rent, Contact-based), Lost & Found (+Claim Requests).
 */
const CC_COMMUNITY = (() => {
  const esc = CC_UI.esc;

  async function renderCommunity(el) {
    CC_UI.loading(el);
    const res = await CC_API.get('/community/posts?size=25');
    el.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h5 class="fw-bold mb-0">Student Community</h5>
        <button id="post-new" class="btn btn-cc-primary btn-sm"><i class="bi bi-pencil-square me-1"></i>New Post / Poll</button>
      </div>
      <div class="d-grid gap-3">${res.content.length ? res.content.map(p => `
        <div class="cc-card">
          <div class="d-flex justify-content-between align-items-start mb-2">
            <div><span class="fw-bold">${esc(p.authorName)}</span> ${CC_UI.badge(p.authorRole,'muted')} ${CC_UI.badge(p.category,'info')} ${p.studyGroupName ? CC_UI.badge(p.studyGroupName,'teal') : ''}</div>
            <span class="small text-muted">${CC_UI.fmtDateTime(p.createdAt)}</span>
          </div>
          ${p.title ? `<h6 class="fw-bold">${esc(p.title)}</h6>` : ''}
          <p class="small mb-2">${esc(p.content)}</p>
          ${p.imageUrl ? `<img src="${esc(p.imageUrl)}" class="img-fluid rounded-3 mb-2 border" style="max-height:280px;">` : ''}
          ${p.category === 'POLL' && p.pollOptions ? `<div class="mb-2 d-grid gap-1">${p.pollOptions.map(o => `
            <button class="btn btn-sm ${p.hasVoted ? 'btn-light border' : 'btn-outline-primary'} d-flex justify-content-between poll-vote" data-pid="${p.id}" data-oid="${o.id}" ${p.hasVoted?'disabled':''}>
              <span>${esc(o.text)}</span><span class="fw-bold">${o.votes} votes</span>
            </button>`).join('')}</div>` : ''}
          <div class="d-flex flex-wrap gap-3 pt-2 border-top small">
            <button class="btn btn-sm btn-link text-decoration-none p-0 post-like ${p.liked?'text-danger fw-bold':'text-muted'}" data-id="${p.id}"><i class="bi ${p.liked?'bi-heart-fill':'bi-heart'} me-1"></i>${p.likeCount} Like</button>
            <button class="btn btn-sm btn-link text-decoration-none text-muted p-0 post-cmt" data-id="${p.id}"><i class="bi bi-chat me-1"></i>${p.commentCount} Comments</button>
            <button class="btn btn-sm btn-link text-decoration-none text-muted p-0 post-share" data-id="${p.id}"><i class="bi bi-share me-1"></i>${p.shareCount} Share</button>
            <button class="btn btn-sm btn-link text-decoration-none text-danger ms-auto p-0 post-report" data-id="${p.id}"><i class="bi bi-flag"></i> Report</button>
          </div>
        </div>`).join('') : CC_UI.empty('bi-chat-dots','No posts yet','Start the first discussion!')}</div>`;

    document.getElementById('post-new').onclick = () => CC_UI.openModal('Create Community Post', `
      <form id="p-form" class="d-grid gap-2">
        <div><label class="form-label small">Category</label><select name="category" id="p-cat" class="form-select"><option>DISCUSSION</option><option>ACADEMIC</option><option>ACHIEVEMENT</option><option>STUDY_GROUP</option><option>POLL</option></select></div>
        <div><label class="form-label small">Title</label><input name="title" class="form-control"></div>
        <div><label class="form-label small">Content *</label><textarea name="content" rows="3" class="form-control" required></textarea></div>
        <div id="poll-extra" class="d-none"><label class="form-label small">Poll Options (comma-separated)</label><input id="poll-opts" class="form-control" placeholder="Option A, Option B, Option C"></div>
        <div><label class="form-label small">Image (optional)</label><input type="file" name="image" class="form-control" accept=".png,.jpg,.jpeg,.webp"></div>
        <button type="submit" class="btn btn-cc-primary mt-2">Publish Post</button>
      </form>`, (m, close) => {
      m.querySelector('#p-cat').onchange = (ev) => m.querySelector('#poll-extra').classList.toggle('d-none', ev.target.value !== 'POLL');
      m.querySelector('#p-form').onsubmit = async (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        if (fd.get('category') === 'POLL') {
          m.querySelector('#poll-opts').value.split(',').map(s=>s.trim()).filter(Boolean).forEach(opt => fd.append('pollOptions', opt));
        }
        try { await CC_API.upload('/community/posts', fd); CC_UI.toast('Published!', 'success'); close(); renderCommunity(el); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
    el.querySelectorAll('.post-like').forEach(b => b.onclick = async () => { await CC_API.post(`/community/posts/${b.dataset.id}/like`, {}); renderCommunity(el); });
    el.querySelectorAll('.post-share').forEach(b => b.onclick = async () => { await CC_API.post(`/community/posts/${b.dataset.id}/share`, {}); CC_UI.toast('Post link shared!', 'success'); renderCommunity(el); });
    el.querySelectorAll('.poll-vote').forEach(b => b.onclick = async () => {
      try { await CC_API.post(`/community/posts/${b.dataset.pid}/vote/${b.dataset.oid}`, {}); CC_UI.toast('Vote recorded!', 'success'); renderCommunity(el); }
      catch (err) { CC_UI.toast(err.message, 'error'); }
    });
    el.querySelectorAll('.post-report').forEach(b => b.onclick = async () => {
      const reason = prompt('Why are you reporting this post?');
      if (!reason) return;
      await CC_API.post('/community/report', { targetType: 'POST', targetId: Number(b.dataset.id), reason });
      CC_UI.toast('Reported for moderation review', 'success');
    });
    el.querySelectorAll('.post-cmt').forEach(b => b.onclick = async () => {
      const cmts = await CC_API.get(`/community/posts/${b.dataset.id}/comments`);
      CC_UI.openModal('Comments', `
        <div class="d-grid gap-2 mb-3">${cmts.length ? cmts.map(c=>`<div class="p-2 bg-light rounded border small"><strong>${esc(c.authorName)}</strong>: ${esc(c.content)}</div>`).join('') : '<div class="small text-muted">No comments yet.</div>'}</div>
        <form id="c-form" class="d-flex gap-2"><input name="content" class="form-control form-control-sm" required placeholder="Write a comment..."><button class="btn btn-cc-primary btn-sm">Send</button></form>`, (m, close) => {
        m.querySelector('#c-form').onsubmit = async (e) => {
          e.preventDefault();
          await CC_API.post(`/community/posts/${b.dataset.id}/comments`, { content: new FormData(e.target).get('content') });
          CC_UI.toast('Comment posted!', 'success'); close(); renderCommunity(el);
        };
      });
    });
  }

  async function renderMarketplace(el) {
    CC_UI.loading(el);
    const res = await CC_API.get('/community/marketplace?size=30');
    el.innerHTML = `
      <div class="alert alert-light border small d-flex justify-content-between align-items-center mb-3">
        <span><i class="bi bi-shield-check text-success me-1"></i><strong>Safe Contact-Based Exchange:</strong> No online payment processing in v1. Contact sellers on campus.</span>
        <button id="mkt-new" class="btn btn-cc-primary btn-sm"><i class="bi bi-plus-lg me-1"></i>Post Listing</button>
      </div>
      <div class="row g-3">${res.content.length ? res.content.map(l => `
        <div class="col-md-6 col-xl-4"><div class="cc-card h-100 d-flex flex-column">
          ${l.imageUrl ? `<img src="${esc(l.imageUrl)}" class="img-fluid rounded mb-2" style="height:160px;object-fit:cover;">` : ''}
          <div class="d-flex justify-content-between mb-1">${CC_UI.badge(l.listingType,'teal')} ${CC_UI.badge(l.category,'info')} ${CC_UI.statusBadge(l.status)}</div>
          <h6 class="fw-bold mb-1">${esc(l.title)}</h6>
          <div class="fs-5 fw-bold text-primary mb-1">₹${esc(l.price)} ${l.listingType==='RENT'?'<small class="text-muted fs-6">/period</small>':''}</div>
          <p class="small text-muted flex-grow-1">${esc(l.description)}</p>
          <div class="small text-muted mb-2">Seller: <strong>${esc(l.sellerName)}</strong> · ${esc(l.itemCondition||'Used')}<br>${esc(l.contactNote||l.sellerEmail)}</div>
          <div class="d-flex gap-2 mt-auto">
            <button class="btn btn-sm btn-outline-danger ms-auto mkt-rep" data-id="${l.id}"><i class="bi bi-flag"></i> Report</button>
          </div>
        </div></div>`).join('') : `<div class="col-12">${CC_UI.empty('bi-bag','No listings yet')}</div>`}</div>`;

    document.getElementById('mkt-new').onclick = () => CC_UI.openModal('Post Marketplace Listing', `
      <form id="m-form" class="row g-2">
        <div class="col-12"><label class="form-label small">Title *</label><input name="title" class="form-control" required></div>
        <div class="col-4"><label class="form-label small">Category</label><select name="category" class="form-select"><option>BOOKS</option><option>STATIONERY</option><option>CALCULATORS</option><option>EQUIPMENT</option><option>ELECTRONICS</option><option>OTHER</option></select></div>
        <div class="col-4"><label class="form-label small">Type</label><select name="listingType" class="form-select"><option>SELL</option><option>RENT</option></select></div>
        <div class="col-4"><label class="form-label small">Price (₹) *</label><input type="number" name="price" class="form-control" required></div>
        <div class="col-6"><label class="form-label small">Condition</label><input name="itemCondition" class="form-control" placeholder="Like New / Good"></div>
        <div class="col-6"><label class="form-label small">Contact Note</label><input name="contactNote" class="form-control" placeholder="Where to meet"></div>
        <div class="col-12"><label class="form-label small">Description *</label><textarea name="description" rows="2" class="form-control" required></textarea></div>
        <div class="col-12"><label class="form-label small">Product Image</label><input type="file" name="image" class="form-control" accept=".png,.jpg,.jpeg,.webp"></div>
        <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Publish Listing</button></div>
      </form>`, (m, close) => {
      m.querySelector('#m-form').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.upload('/community/marketplace', new FormData(e.target)); CC_UI.toast('Listing posted!', 'success'); close(); renderMarketplace(el); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
    el.querySelectorAll('.mkt-rep').forEach(b => b.onclick = async () => {
      const reason = prompt('Reason for reporting this listing:'); if (!reason) return;
      await CC_API.post('/community/report', { targetType: 'LISTING', targetId: Number(b.dataset.id), reason });
      CC_UI.toast('Listing reported', 'success');
    });
  }

  async function renderLostFound(el, isAdmin = false) {
    CC_UI.loading(el);
    const [res, claims] = await Promise.all([
      CC_API.get('/community/lost-found?size=30'),
      isAdmin ? CC_API.get('/community/lost-found/claims') : Promise.resolve([])
    ]);
    el.innerHTML = `
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h5 class="fw-bold mb-0">Lost & Found</h5>
        <button id="lf-new" class="btn btn-cc-primary btn-sm"><i class="bi bi-plus-lg me-1"></i>Report Item</button>
      </div>
      <div class="row g-3 mb-4">${res.content.length ? res.content.map(i => `
        <div class="col-md-6 col-xl-4"><div class="cc-card h-100 d-flex flex-column">
          ${i.imageUrl ? `<img src="${esc(i.imageUrl)}" class="img-fluid rounded mb-2" style="height:150px;object-fit:cover;">` : ''}
          <div class="d-flex justify-content-between mb-1">${CC_UI.badge(i.type, i.type==='LOST'?'danger':'success')} ${CC_UI.statusBadge(i.status)}</div>
          <h6 class="fw-bold">${esc(i.title)}</h6>
          <p class="small text-muted flex-grow-1">${esc(i.description)}</p>
          <div class="small text-muted mb-2"><i class="bi bi-geo-alt me-1"></i>${esc(i.locationDescription)} · ${esc(i.itemDate)}<br>Reported by ${esc(i.reporterName)}</div>
          ${i.status === 'OPEN' ? `<button class="btn btn-sm btn-outline-primary lf-claim mt-auto" data-id="${i.id}">Submit Claim / Info</button>` : ''}
        </div></div>`).join('') : `<div class="col-12">${CC_UI.empty('bi-search','No lost or found items')}</div>`}</div>
      ${isAdmin ? `<div class="cc-table-wrap"><div class="p-3 border-bottom fw-bold">Claim Requests Queue</div>
        <table class="table cc-table"><thead><tr><th>Item</th><th>Claimant</th><th>Details</th><th>Status</th><th>Action</th></tr></thead>
        <tbody>${claims.length ? claims.map(c=>`<tr><td>${esc(c.itemTitle)}</td><td>${esc(c.claimantName)}</td><td class="small">${esc(c.message)}</td><td>${CC_UI.statusBadge(c.status)}</td>
          <td>${c.status==='PENDING' ? `<button class="btn btn-sm btn-outline-success py-0 cl-act" data-id="${c.id}" data-st="APPROVED">Approve</button> <button class="btn btn-sm btn-outline-danger py-0 cl-act" data-id="${c.id}" data-st="REJECTED">Reject</button>` : '-'}</td></tr>`).join('') : `<tr><td colspan="5">${CC_UI.empty('bi-inbox','No claim requests')}</td></tr>`}</tbody></table></div>` : ''}`;

    document.getElementById('lf-new').onclick = () => CC_UI.openModal('Report Lost / Found Item', `
      <form id="lf-form" class="row g-2">
        <div class="col-4"><label class="form-label small">Type</label><select name="type" class="form-select"><option>LOST</option><option>FOUND</option></select></div>
        <div class="col-4"><label class="form-label small">Category *</label><input name="category" class="form-control" required placeholder="Electronics"></div>
        <div class="col-4"><label class="form-label small">Date *</label><input type="date" name="itemDate" class="form-control" required value="${new Date().toISOString().slice(0,10)}"></div>
        <div class="col-12"><label class="form-label small">Item Title *</label><input name="title" class="form-control" required></div>
        <div class="col-12"><label class="form-label small">Campus Location *</label><input name="locationDescription" class="form-control" required></div>
        <div class="col-12"><label class="form-label small">Description *</label><textarea name="description" rows="2" class="form-control" required></textarea></div>
        <div class="col-12"><label class="form-label small">Image (optional)</label><input type="file" name="image" class="form-control" accept=".png,.jpg,.jpeg,.webp"></div>
        <div class="col-12"><button type="submit" class="btn btn-cc-primary w-100 mt-2">Submit Report</button></div>
      </form>`, (m, close) => {
      m.querySelector('#lf-form').onsubmit = async (e) => {
        e.preventDefault();
        try { await CC_API.upload('/community/lost-found', new FormData(e.target)); CC_UI.toast('Item reported!', 'success'); close(); renderLostFound(el, isAdmin); }
        catch (err) { CC_UI.toast(err.message, 'error'); }
      };
    });
    el.querySelectorAll('.lf-claim').forEach(b => b.onclick = async () => {
      const msg = prompt('Describe identifying details to claim or return this item:'); if (!msg) return;
      await CC_API.post(`/community/lost-found/${b.dataset.id}/claim`, { message: msg });
      CC_UI.toast('Claim request submitted!', 'success');
    });
    el.querySelectorAll('.cl-act').forEach(b => b.onclick = async () => {
      await CC_API.patch(`/community/lost-found/claims/${b.dataset.id}`, { status: b.dataset.st });
      CC_UI.toast('Claim updated!', 'success'); renderLostFound(el, isAdmin);
    });
  }

  return { renderCommunity, renderMarketplace, renderLostFound };
})();
