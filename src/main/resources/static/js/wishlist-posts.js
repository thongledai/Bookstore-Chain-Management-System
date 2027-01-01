(function () {
  'use strict';

  var OB = window.BookLoop;
  var tabs = document.getElementById('likedTabs');
  if (!OB || !OB.posts || !tabs || !OB.auth.isLoggedIn() || !OB.auth.hasRole(OB.ROLE_CUSTOMER)) { return; }

  var KINDS = {
    video: { loai: 'VIDEO', css: 'is-video', empty: 'Bạn chưa thả tim video nào.', href: '/videos', go: 'Xem video sách' },
    peek: { loai: 'LAT_THU', css: 'is-peek', empty: 'Bạn chưa thả tim bài lật thử nào.', href: '/lat-thu-sach', go: 'Đọc các bài lật thử' }
  };
  var list = document.getElementById('likedList');
  var current = 'books';
  var page = 0;
  var sequence = 0;

  function $(id) { return document.getElementById(id); }
  function show(id, visible) { $(id).classList.toggle('d-none', !visible); }

  function card(p) {
    if (p.loai !== 'VIDEO') { return OB.posts.peekCard(p); }
    return OB.posts.videoCard(p).replace('</article>', OB.posts.likeButton(p) + '</article>');
  }

  function state(html) { $('likedState').innerHTML = html; show('likedState', !!html); }

  function load() {
    var request = ++sequence;
    var kind = KINDS[current];
    show('likedMore', false);
    if (page === 0) { list.innerHTML = ''; }
    state('Đang tải...');
    OB.request('GET', '/api/posts/liked?loai=' + kind.loai + '&page=' + page).then(function (data) {
      if (request !== sequence) { return; }
      list.insertAdjacentHTML('beforeend', data.content.map(card).join(''));
      show('likedMore', page + 1 < data.totalPages);
      state(list.children.length ? '' : kind.empty + '<br><a class="btn btn-accent mt-3" href="' + kind.href + '">' + kind.go + '</a>');
    }, function (err) {
      if (request !== sequence || OB.auth.handleAuthError(err, OB.ROLE_CUSTOMER)) { return; }
      state(OB.escapeHtml(err.message));
    });
  }

  function select(name, remember) {
    current = KINDS[name] ? name : 'books';
    tabs.querySelectorAll('[data-liked]').forEach(function (tab) {
      var on = tab.getAttribute('data-liked') === current;
      tab.classList.toggle('active', on);
      tab.setAttribute('aria-selected', String(on));
      tab.tabIndex = on ? 0 : -1;
      if (on) { $('likedPosts').setAttribute('aria-labelledby', tab.id); }
    });
    var books = current === 'books';
    show('likedBooks', books);
    show('likedPosts', !books);
    $('wishlistCount').classList.toggle('invisible', !books);
    if (remember) { window.history.replaceState(null, '', books ? window.location.pathname : '#' + current); }
    sequence++;
    page = 0;
    if (!books) {
      list.className = 'liked-posts ' + KINDS[current].css;
      load();
    }
  }

  tabs.addEventListener('click', function (event) {
    var tab = event.target.closest('[data-liked]');
    if (tab) { select(tab.getAttribute('data-liked'), true); }
  });
  tabs.addEventListener('keydown', function (event) {
    var step = event.key === 'ArrowRight' ? 1 : event.key === 'ArrowLeft' ? -1 : 0;
    if (!step) { return; }
    var all = Array.prototype.slice.call(tabs.querySelectorAll('[data-liked]'));
    var next = all[(all.indexOf(document.activeElement) + step + all.length) % all.length];
    next.focus();
    select(next.getAttribute('data-liked'), true);
  });
  $('likedMore').addEventListener('click', function () { page++; load(); });

  show('likedTabs', true);
  if (KINDS[window.location.hash.slice(1)]) { select(window.location.hash.slice(1)); }
})();
