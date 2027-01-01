(function () {
  'use strict';

  var OB = window.BookLoop;
  var page = document.querySelector('[data-viewed-book-id]');
  var videos = document.getElementById('bookVideos');
  var peeks = document.getElementById('bookPeeks');
  if (!OB || !OB.posts || !page || !videos || !peeks) { return; }

  var esc = OB.escapeHtml;
  var posts = {};
  var viewer = null;
  var comments = null;
  var opener = null;

  function part(name) { return viewer.querySelector('[data-part="' + name + '"]'); }
  function poster(url) { return url.replace(/\.[a-z0-9]+$/i, '.jpg'); }

  function load(type, draw) {
    OB.request('GET', '/api/posts?loai=' + type + '&maSach=' + encodeURIComponent(page.getAttribute('data-viewed-book-id')) + '&size=12')
      .then(function (data) {
        data.content.forEach(function (p) { posts[p.maBaiDang] = p; });
        draw(data.content);
      }, function () { return null; });
  }

  function drawVideos(list) {
    var playable = list.filter(function (p) { return OB.posts.videoUrl(p.videoUrl); });
    videos.querySelector('.book-video-row').innerHTML = playable.map(function (p) {
      return '<a class="book-video-thumb" href="/videos?bai=' + Number(p.maBaiDang) + '" title="' + esc(p.tieuDe) + '" aria-label="Mở video: ' + esc(p.tieuDe) + '">'
        + '<img src="' + esc(poster(OB.posts.videoUrl(p.videoUrl))) + '" alt="" loading="lazy"><i class="bi bi-play-fill" aria-hidden="true"></i></a>';
    }).join('');
    videos.classList.toggle('d-none', !playable.length);
  }

  function drawPeeks(list) {
    var row = peeks.querySelector('.book-peeks');
    row.innerHTML = list.map(OB.posts.peekCard).join('');
    Array.prototype.forEach.call(row.children, function (card, index) {
      var id = list[index].maBaiDang;
      card.querySelector('h3 a').setAttribute('data-view-post', id);
      card.querySelector('.peek-card-text').insertAdjacentHTML('afterend',
        '<button type="button" class="peek-read" data-view-post="' + Number(id) + '">Đọc cả bài</button>');
    });
    peeks.classList.toggle('d-none', !list.length);
  }

  function createViewer() {
    viewer = document.createElement('div');
    viewer.className = 'modal fade book-viewer';
    viewer.tabIndex = -1;
    viewer.setAttribute('aria-labelledby', 'bookViewerTitle');
    viewer.setAttribute('aria-hidden', 'true');
    viewer.innerHTML = '<div class="modal-dialog modal-dialog-centered modal-lg"><div class="modal-content"><div class="book-viewer-body">'
      + '<div class="book-viewer-info"><div class="book-viewer-scroll" data-part="scroll">'
      + '<div class="book-viewer-head"><div data-part="meta"></div><button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button></div>'
      + '<h2 id="bookViewerTitle"></h2><p class="book-viewer-text" data-part="text"></p><div class="post-actions" data-part="like"></div>'
      + '<h3>Bình luận (<span data-part="count"></span>)</h3><div data-part="comments"></div></div><div data-part="form"></div></div></div></div></div>';
    document.body.appendChild(viewer);
    comments = OB.posts.createComments(part('comments'), part('form'));
    viewer.addEventListener('hidden.bs.modal', function () {
      comments.close();
      if (opener) { opener.focus(); }
    });
  }

  function open(id) {
    var p = posts[id];
    if (!viewer) { createViewer(); }
    part('meta').innerHTML = OB.posts.tag(p) + ' <span class="small text-muted">' + esc(p.tenCuaHang) + ' · ' + esc(OB.posts.ago(p.ngayTao)) + '</span>';
    viewer.querySelector('#bookViewerTitle').textContent = p.tieuDe;
    part('text').textContent = p.noiDung;
    part('like').innerHTML = OB.posts.likeButton(p);
    part('count').setAttribute('data-comment-count', p.maBaiDang);
    part('count').textContent = p.soBinhLuan;
    comments.open(p.maBaiDang);
    window.bootstrap.Modal.getOrCreateInstance(viewer).show();
    part('scroll').scrollTop = 0;
  }

  document.addEventListener('click', function (event) {
    var button = event.target.closest('[data-view-post]');
    if (!button || event.ctrlKey || event.metaKey || event.shiftKey) { return; }
    event.preventDefault();
    opener = button;
    open(Number(button.getAttribute('data-view-post')));
  });

  document.addEventListener('keydown', function (event) {
    if (event.key === 'Escape' && viewer && viewer.classList.contains('show') && !viewer.contains(event.target)) {
      window.bootstrap.Modal.getOrCreateInstance(viewer).hide();
    }
  });

  document.addEventListener('ob:post', function (event) {
    var post = posts[event.detail.maBaiDang];
    if (post) { Object.assign(post, event.detail); }
  });

  load('VIDEO', drawVideos);
  load('LAT_THU', drawPeeks);
})();
