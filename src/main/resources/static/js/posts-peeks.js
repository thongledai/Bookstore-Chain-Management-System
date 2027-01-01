/* Trang "Lật thử sách": dòng bài viết ngắn của các cửa hàng. */
(function () {
  'use strict';

  var OB = window.BookLoop;
  var list = document.getElementById('peekFeed');
  if (!OB || !OB.posts || !list) { return; }

  var first = Number(new URLSearchParams(window.location.search).get('bai')) || null;
  var sort = 'moi-nhat';
  var page = 0;
  var sequence = 0;

  function $(id) { return document.getElementById(id); }
  function state(text) { $('peekState').textContent = text; $('peekState').classList.toggle('d-none', !text); }

  function load() {
    var request = ++sequence;
    $('peekMore').classList.add('d-none');
    state('Đang tải bài viết...');
    // Mở từ một bài cụ thể: bài đó đứng đầu, sau đó mới tới danh sách chung.
    var pinned = page === 0 && first
      ? OB.request('GET', '/api/posts/' + first).catch(function (err) { first = null; OB.toast(err.message, 'warning'); return null; })
      : Promise.resolve(null);
    Promise.all([pinned, OB.request('GET', '/api/posts?loai=LAT_THU&sort=' + sort + '&page=' + page + '&size=10')]).then(function (r) {
      if (request !== sequence) { return; }
      var posts = r[1].content.filter(function (p) { return p.maBaiDang !== first; });
      if (r[0]) { posts.unshift(r[0]); }
      if (page === 0) { list.innerHTML = ''; }
      list.insertAdjacentHTML('beforeend', posts.map(OB.posts.feedCard).join(''));
      $('peekMore').classList.toggle('d-none', page + 1 >= r[1].totalPages);
      state(list.children.length ? '' : 'Chưa có bài viết nào.');
    }).catch(function (err) { if (request === sequence) { state(err.message); } });
  }

  $('peekMore').addEventListener('click', function () { page++; load(); });
  $('peekSort').addEventListener('click', function (event) {
    var chip = event.target.closest('[data-sort]');
    if (!chip) { return; }
    sort = chip.getAttribute('data-sort');
    first = null;
    page = 0;
    this.querySelectorAll('[data-sort]').forEach(function (c) {
      c.classList.toggle('active', c === chip);
      c.setAttribute('aria-pressed', String(c === chip));
    });
    load();
  });

  load();
})();
