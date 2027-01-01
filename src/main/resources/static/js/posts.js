/*
 * Phần dùng chung của bài đăng (video và "Lật thử sách"): vẽ thẻ, thả tim, ngăn bình luận.
 * Trang nào cần chỉ gọi OB.posts.*; nút có [data-post-like] / [data-post-comments] tự hoạt động ở mọi nơi.
 */
(function () {
  'use strict';

  var OB = window.BookLoop;
  if (!OB || OB.posts) { return; }

  var Auth = OB.auth;
  var esc = OB.escapeHtml;
  var STYLES = { GIOI_THIEU: 'Giới thiệu', QUANG_CAO: 'Quảng cáo', TRICH_DOAN: 'Trích đoạn', COT_TRUYEN: 'Cốt truyện', TOM_TAT: 'Tóm tắt' };
  var COMMENT_PAGE_SIZE = 20;
  var drawer = null;
  var drawerComments = null;
  var formCount = 0;

  function imageUrl(value) { return /^https?:\/\//i.test(value || '') ? value : null; }

  function videoUrl(value) {
    try {
      var url = new URL(value);
      return url.protocol === 'https:' && url.hostname === 'res.cloudinary.com' ? url.href : null;
    } catch (e) { return null; }
  }

  function ago(value) {
    var time = new Date(value).getTime();
    if (!time) { return ''; }
    var minutes = Math.floor((Date.now() - time) / 60000);
    if (minutes < 1) { return 'Vừa xong'; }
    if (minutes < 60) { return minutes + ' phút trước'; }
    if (minutes < 1440) { return Math.floor(minutes / 60) + ' giờ trước'; }
    if (minutes < 10080) { return Math.floor(minutes / 1440) + ' ngày trước'; }
    return new Date(value).toLocaleDateString('vi-VN');
  }

  function initial(name) { return esc((name || '?').trim().charAt(0).toUpperCase()); }

  function likeButton(p) {
    return '<button type="button" class="post-action' + (p.daThich ? ' is-liked' : '') + '" data-post-like="' + Number(p.maBaiDang) + '" aria-pressed="' + !!p.daThich + '" aria-label="Thả tim">' +
      '<i class="bi ' + (p.daThich ? 'bi-heart-fill' : 'bi-heart') + '" aria-hidden="true"></i><span data-like-count>' + Number(p.soTim) + '</span></button>';
  }

  function commentButton(p) {
    return '<button type="button" class="post-action" data-post-comments="' + Number(p.maBaiDang) + '" data-post-title="' + esc(p.tieuDe) + '" aria-label="Xem bình luận">' +
      '<i class="bi bi-chat" aria-hidden="true"></i><span data-comment-count="' + Number(p.maBaiDang) + '">' + Number(p.soBinhLuan) + '</span></button>';
  }

  function tag(p) {
    return '<span class="post-tag' + (p.kieu === 'QUANG_CAO' ? ' is-ad' : '') + '">' + esc(STYLES[p.kieu] || p.kieu) + '</span>';
  }

  // Dải sách gắn dưới bài: bấm vào sách để xem, nút bên phải để thêm vào giỏ.
  function bookStrip(p) {
    var image = imageUrl(p.hinhAnhUrl);
    return '<div class="post-book"><a class="post-book-link" href="/books/' + Number(p.maSach) + '">' +
      (image ? '<img src="' + esc(image) + '" alt="" loading="lazy" referrerpolicy="no-referrer">' : '<span class="post-book-blank" aria-hidden="true"><i class="bi bi-book"></i></span>') +
      '<span class="post-book-text"><strong>' + esc(p.tenSach) + '</strong><span class="post-book-price">' + esc(OB.formatMoney(p.giaBan)) + '</span></span></a>' +
      (p.soLuongTon > 0
        ? '<button type="button" class="btn btn-accent btn-sm" data-add-to-cart data-requires-login data-so-luong="1" data-ma-sach="' + Number(p.maSach) + '"><i class="bi bi-cart-plus me-1" aria-hidden="true"></i><span class="post-book-add">Thêm vào giỏ</span></button>'
        : '<span class="small text-muted">Hết hàng</span>') + '</div>';
  }

  // Thẻ nhỏ ở hàng "Lật thử sách" trên trang chủ và trang chi tiết sách.
  function peekCard(p) {
    var video = p.loai === 'VIDEO';
    var href = (video ? '/videos?bai=' : '/lat-thu-sach?bai=') + Number(p.maBaiDang);
    return '<article class="peek-card"><div class="peek-card-top">' + tag(p) + '<span class="small text-muted">' + esc(ago(p.ngayTao)) + '</span></div>' +
      '<h3><a href="' + href + '">' + (video ? '<i class="bi bi-play-circle me-1" aria-hidden="true"></i>' : '') + esc(p.tieuDe) + '</a></h3>' +
      '<p class="peek-card-text">' + esc(p.noiDung) + '</p>' +
      '<a class="peek-card-book" href="/books/' + Number(p.maSach) + '"><i class="bi bi-book" aria-hidden="true"></i><span>' + esc(p.tenSach) + '</span></a>' +
      '<div class="post-actions">' + likeButton(p) + commentButton(p) + '</div></article>';
  }

  function videoCard(p) {
    var url = videoUrl(p.videoUrl);
    if (!url) { return ''; }
    return '<article class="video-card"><a class="video-card-cover" href="/videos?bai=' + Number(p.maBaiDang) + '" aria-label="Xem video: ' + esc(p.tieuDe) + '">' +
      '<img src="' + esc(url.replace(/\.[a-z0-9]+$/i, '.jpg')) + '" alt="" loading="lazy" onerror="this.remove()"><i class="bi bi-play-fill" aria-hidden="true"></i>' +
      '<span class="video-card-likes"><i class="bi bi-heart-fill" aria-hidden="true"></i><span>' + Number(p.soTim) + '</span></span></a>' +
      '<h3><a href="/videos?bai=' + Number(p.maBaiDang) + '">' + esc(p.tieuDe) + '</a></h3>' +
      '<a class="video-card-book" href="/books/' + Number(p.maSach) + '"><span>' + esc(p.tenSach) + '</span><strong>' + esc(OB.formatMoney(p.giaBan)) + '</strong></a></article>';
  }

  // Bài đầy đủ ở trang "Lật thử sách".
  function feedCard(p) {
    return '<article class="panel feed-card" id="bai-' + Number(p.maBaiDang) + '"><header class="feed-card-head"><span class="post-avatar" aria-hidden="true">' + initial(p.tenCuaHang) + '</span>' +
      '<div class="flex-grow-1"><a class="fw-semibold" href="/books/search?maCH=' + Number(p.maCH) + '">' + esc(p.tenCuaHang) + '</a>' +
      '<div class="small text-muted">' + esc(ago(p.ngayTao)) + '</div></div>' + tag(p) + '</header>' +
      '<h2>' + esc(p.tieuDe) + '</h2><p class="feed-card-text">' + esc(p.noiDung) + '</p>' + bookStrip(p) +
      '<div class="post-actions">' + likeButton(p) + commentButton(p) + '</div></article>';
  }

  function askLogin() {
    OB.toast('Đăng nhập để thả tim và bình luận.', 'warning', { duration: 5000, link: { href: Auth.loginUrl(), text: 'Đăng nhập' } });
  }

  function paintLike(id, liked, count) {
    document.querySelectorAll('[data-post-like="' + id + '"]').forEach(function (btn) {
      btn.classList.toggle('is-liked', liked);
      btn.setAttribute('aria-pressed', String(liked));
      btn.querySelector('i').className = 'bi ' + (liked ? 'bi-heart-fill' : 'bi-heart');
      btn.querySelector('[data-like-count]').textContent = count;
    });
    document.dispatchEvent(new window.CustomEvent('ob:post', { detail: { maBaiDang: Number(id), daThich: liked, soTim: count } }));
  }

  // Đổi giao diện ngay khi bấm; máy chủ báo lỗi thì trả về trạng thái cũ.
  function toggleLike(btn) {
    if (!Auth.isLoggedIn()) { askLogin(); return; }
    if (btn.disabled) { return; }
    var id = btn.getAttribute('data-post-like');
    var liked = btn.getAttribute('aria-pressed') === 'true';
    var count = Number(btn.querySelector('[data-like-count]').textContent) || 0;
    var all = document.querySelectorAll('[data-post-like="' + id + '"]');
    all.forEach(function (b) { b.disabled = true; });
    paintLike(id, !liked, Math.max(0, count + (liked ? -1 : 1)));
    OB.request(liked ? 'DELETE' : 'PUT', '/api/posts/' + id + '/like').then(function (r) {
      paintLike(id, r.daThich, r.soTim);
    }).catch(function (err) {
      paintLike(id, liked, count);
      if (!Auth.handleAuthError(err)) { OB.toast(err.message, 'danger'); }
    }).then(function () { all.forEach(function (b) { b.disabled = false; }); });
  }

  /* ---------- Ngăn bình luận ---------- */

  function commentHtml(c) {
    var avatar = imageUrl(c.avatarUrl);
    return '<div class="post-comment"><span class="post-avatar" aria-hidden="true">' +
      (avatar ? '<img src="' + esc(avatar) + '" alt="" referrerpolicy="no-referrer">' : initial(c.ten)) + '</span><div class="post-comment-body"><div><strong>' + esc(c.ten) + '</strong>' +
      (c.laCuaHang ? ' <span class="post-tag">Cửa hàng</span>' : '') + '</div>' +
      '<div class="post-comment-text">' + esc(c.noiDung) + '</div>' +
      '<div class="post-comment-meta">' + esc(ago(c.ngayTao)) +
      (c.coTheXoa ? '<button type="button" class="btn btn-link btn-sm p-0" data-delete-comment="' + Number(c.maBinhLuan) + '">Xóa</button>' : '') + '</div></div></div>';
  }

  function createComments(listRoot, formRoot) {
    var EMPTY = 'Chưa có bình luận nào. Bạn là người đầu tiên nhé.';
    var inputId = 'postCommentText' + (++formCount);
    var current = null;
    var page = 0;
    var sequence = 0;
    var sending = false;

    listRoot.innerHTML = '<div data-c="list"></div><p class="small text-muted text-center py-3 mb-0 d-none" data-c="state" role="status"></p>' +
      '<button type="button" class="btn btn-outline-brown btn-sm d-none w-100" data-c="more">Xem thêm bình luận</button>';
    formRoot.innerHTML = '<form class="post-comment-form" data-c="form"><label class="visually-hidden" for="' + inputId + '">Viết bình luận</label>' +
      '<textarea class="form-control" id="' + inputId + '" rows="1" maxlength="500" required placeholder="Thêm bình luận..." data-c="text"></textarea>' +
      '<button type="submit" class="btn btn-accent" data-c="send" aria-label="Gửi bình luận"><i class="bi bi-send-fill" aria-hidden="true"></i></button></form>' +
      '<p class="post-comment-login d-none" data-c="login"><a href="#">Đăng nhập</a> để bình luận.</p>';

    function $(name) { return listRoot.querySelector('[data-c="' + name + '"]') || formRoot.querySelector('[data-c="' + name + '"]'); }

    function state(text) {
      $('state').textContent = text || '';
      $('state').classList.toggle('d-none', !text);
    }

    function load() {
      var request = ++sequence;
      $('more').classList.add('d-none');
      state('Đang tải bình luận...');
      OB.request('GET', '/api/posts/' + current + '/comments?page=' + page + '&size=' + COMMENT_PAGE_SIZE).then(function (data) {
        if (request !== sequence) { return; }
        if (page === 0) { $('list').innerHTML = ''; }
        $('list').insertAdjacentHTML('beforeend', data.content.map(commentHtml).join(''));
        $('more').classList.toggle('d-none', page + 1 >= data.totalPages);
        state(data.totalElements ? '' : EMPTY);
      }).catch(function (err) {
        if (request === sequence) { state(err.message); }
      });
    }

    function changeCount(id, delta) {
      var count = 0;
      document.querySelectorAll('[data-comment-count="' + id + '"]').forEach(function (x) {
        count = Math.max(0, (Number(x.textContent) || 0) + delta);
        x.textContent = count;
      });
      document.dispatchEvent(new window.CustomEvent('ob:post', { detail: { maBaiDang: Number(id), soBinhLuan: count } }));
    }

    $('more').addEventListener('click', function () { page++; load(); });

    $('text').addEventListener('keydown', function (event) {
      if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
        event.preventDefault();
        $('form').requestSubmit();
      }
    });

    $('form').addEventListener('submit', function (event) {
      event.preventDefault();
      var text = $('text').value.trim();
      if (!text || sending || !current) { return; }
      var id = current;
      sending = true;
      $('send').disabled = true;
      OB.request('POST', '/api/posts/' + id + '/comments', { noiDung: text }).then(function (c) {
        changeCount(id, 1);
        if (current !== id) { return; }
        $('text').value = '';
        state('');
        $('list').insertAdjacentHTML('afterbegin', commentHtml(c));
      }).catch(function (err) {
        if (!Auth.handleAuthError(err)) { OB.toast(err.message, 'danger'); }
      }).then(function () { sending = false; $('send').disabled = false; });
    });

    $('list').addEventListener('click', function (event) {
      var btn = event.target.closest('[data-delete-comment]');
      if (!btn) { return; }
      var id = current;
      btn.disabled = true;
      OB.request('DELETE', '/api/posts/comments/' + btn.getAttribute('data-delete-comment')).then(function () {
        btn.closest('.post-comment').remove();
        changeCount(id, -1);
        if (current === id && !$('list').children.length) { state(EMPTY); }
      }).catch(function (err) {
        btn.disabled = false;
        if (!Auth.handleAuthError(err)) { OB.toast(err.message, 'danger'); }
      });
    });

    return {
      open: function (id) {
        current = id;
        page = 0;
        $('list').innerHTML = '';
        $('text').value = '';
        var loggedIn = Auth.isLoggedIn();
        $('form').classList.toggle('d-none', !loggedIn);
        $('login').classList.toggle('d-none', loggedIn);
        $('login').querySelector('a').href = Auth.loginUrl();
        load();
      },
      close: function () { current = null; sequence++; },
      focus: function () { ($('form').classList.contains('d-none') ? $('login').querySelector('a') : $('text')).focus(); }
    };
  }

  function openComments(btn) {
    if (!drawer) {
      drawer = document.createElement('div');
      drawer.className = 'offcanvas offcanvas-end post-comments';
      drawer.tabIndex = -1;
      drawer.setAttribute('aria-labelledby', 'postCommentsTitle');
      drawer.innerHTML = '<div class="offcanvas-header"><div><h2 class="offcanvas-title h5" id="postCommentsTitle">Bình luận</h2><div class="small text-muted" data-drawer-post></div></div>' +
        '<button type="button" class="btn-close" data-bs-dismiss="offcanvas" aria-label="Đóng"></button></div><div class="offcanvas-body"></div><div data-drawer-form></div>';
      document.body.appendChild(drawer);
      drawerComments = createComments(drawer.querySelector('.offcanvas-body'), drawer.querySelector('[data-drawer-form]'));
      drawer.addEventListener('hidden.bs.offcanvas', drawerComments.close);
    }
    drawer.querySelector('[data-drawer-post]').textContent = btn.getAttribute('data-post-title') || '';
    window.bootstrap.Offcanvas.getOrCreateInstance(drawer).show();
    drawerComments.open(btn.getAttribute('data-post-comments'));
  }

  document.addEventListener('click', function (event) {
    if (!event.target.closest) { return; }
    var like = event.target.closest('[data-post-like]');
    if (like) { toggleLike(like); return; }
    var comments = event.target.closest('[data-post-comments]');
    if (comments) { (OB.posts.onComments || openComments)(comments); }
  });

  // Hàng bài cuộn ngang; không có bài hoặc lỗi thì ẩn cả khối để trang không có tiêu đề trống.
  function loadRow(section, list, query, card) {
    return OB.request('GET', '/api/posts?' + query).then(function (data) {
      list.innerHTML = data.content.map(card || peekCard).join('');
      section.classList.toggle('d-none', !list.children.length);
    }).catch(function () { section.classList.add('d-none'); });
  }

  OB.posts = { styles: STYLES, ago: ago, tag: tag, videoUrl: videoUrl, likeButton: likeButton, commentButton: commentButton,
    bookStrip: bookStrip, feedCard: feedCard, peekCard: peekCard, videoCard: videoCard, loadRow: loadRow, createComments: createComments, initial: initial };
})();
