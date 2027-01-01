(function () {
  'use strict';

  var OB = window.BookLoop;
  var feed = document.getElementById('videoFeed');
  if (!OB || !OB.posts || !feed) { return; }

  var PAGE_SIZE = 6;
  var esc = OB.escapeHtml;
  var first = Number(new URLSearchParams(window.location.search).get('bai')) || null;
  var reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var narrow = window.matchMedia('(max-width: 991.98px)');
  var posts = {};
  var page = 0;
  var loading = false;
  var finished = false;
  var muted = true;
  var active = null;
  var activeId = null;
  var shopSequence = 0;

  function $(id) { return document.getElementById(id); }
  function show(id, on) { $(id).classList.toggle('d-none', !on); }
  function state(text) { $('videoState').textContent = text; show('videoState', !!text); }
  function thumbnail(url) { return url.replace(/\.[a-z0-9]+$/i, '.jpg'); }
  function shopUrl(p) { return '/books/search?maCH=' + Number(p.maCH); }
  function linkOf(id) { return window.location.origin + '/videos?bai=' + id; }

  var comments = OB.posts.createComments($('watchComments'), $('watchForm'));

  function slide(p) {
    return '<section class="watch-slide" data-id="' + Number(p.maBaiDang) + '" aria-label="' + esc(p.tieuDe) + '"><div class="watch-blur"></div>' +
      '<video src="' + esc(OB.posts.videoUrl(p.videoUrl)) + '" loop playsinline preload="none" tabindex="0" aria-label="Video: ' + esc(p.tieuDe) + '. Bấm để phát hoặc dừng"></video>' +
      '<span class="watch-play" aria-hidden="true"><i class="bi bi-play-fill"></i></span>' +
      '<div class="watch-overlay"><div class="watch-overlay-info"><a href="' + shopUrl(p) + '">' + esc(p.tenCuaHang) + '</a><h2>' + esc(p.tieuDe) + '</h2>' + OB.posts.bookStrip(p) + '</div>' +
      '<div class="watch-rail">' + OB.posts.likeButton(p) + OB.posts.commentButton(p) + '</div></div>' +
      '<input type="range" class="watch-seek" min="0" max="1000" value="0" aria-label="Tua video"></section>';
  }

  function prepare(item) {
    var video = item.querySelector('video');
    var seek = item.querySelector('.watch-seek');
    item.querySelector('.watch-blur').style.backgroundImage = 'url("' + thumbnail(video.src) + '")';
    video.addEventListener('play', function () { item.classList.add('is-playing'); });
    video.addEventListener('pause', function () { item.classList.remove('is-playing'); });
    video.addEventListener('timeupdate', function () { if (video.duration) { seek.value = video.currentTime / video.duration * 1000; } });
    seek.addEventListener('input', function () { if (video.duration) { video.currentTime = seek.value / 1000 * video.duration; } });
    watcher.observe(item);
  }

  function play(video) {
    video.muted = muted;
    var promise = video.play();
    if (promise) { promise.catch(function () { }); }
  }

  function drawPanel(p) {
    $('watchAbout').innerHTML = '<div class="watch-about"><div class="watch-shop"><span class="post-avatar" aria-hidden="true">' + OB.posts.initial(p.tenCuaHang) + '</span>' +
      '<div class="watch-shop-name"><a href="' + shopUrl(p) + '">' + esc(p.tenCuaHang) + '</a><div class="small text-muted">' + esc(OB.posts.ago(p.ngayTao)) + ' · ' + esc(OB.posts.styles[p.kieu] || '') + '</div></div>' +
      '<a class="btn btn-accent" href="' + shopUrl(p) + '">Xem cửa hàng</a></div>' +
      '<h1>' + esc(p.tieuDe) + '</h1><p class="watch-text is-short">' + esc(p.noiDung) + '</p><button type="button" class="watch-more d-none" aria-expanded="false">Xem thêm</button>' +
      OB.posts.bookStrip(p) + '</div>' +
      '<div class="watch-stats">' + OB.posts.likeButton(p) + OB.posts.commentButton(p) + '</div>' +
      '<div class="watch-link"><span>' + esc(linkOf(p.maBaiDang)) + '</span><button type="button" data-copy>Sao chép liên kết</button></div>';
    $('watchCommentCount').setAttribute('data-comment-count', p.maBaiDang);
    $('watchCommentCount').textContent = p.soBinhLuan;
    show('watchScroll', true);
    $('watchScroll').scrollTop = 0;
    var text = $('watchAbout').querySelector('.watch-text');
    $('watchAbout').querySelector('.watch-more').classList.toggle('d-none', text.scrollHeight <= text.clientHeight + 1);
    selectTab(false);
    comments.open(p.maBaiDang);
  }

  function selectTab(shop) {
    [['watchTabComments', 'watchComments', !shop], ['watchTabShop', 'watchShop', shop]].forEach(function (t) {
      $(t[0]).setAttribute('aria-selected', String(t[2]));
      $(t[0]).tabIndex = t[2] ? 0 : -1;
      show(t[1], t[2]);
    });
    show('watchForm', !shop);
    if (shop) { loadShop(); }
  }

  function loadShop() {
    var request = ++shopSequence;
    var id = activeId;
    $('watchShop').innerHTML = '<p class="text-muted text-center py-3">Đang tải video...</p>';
    OB.request('GET', '/api/posts?loai=VIDEO&maCH=' + posts[id].maCH + '&size=30').then(function (data) {
      if (request !== shopSequence || id !== activeId) { return; }
      var others = data.content.filter(function (p) { return p.maBaiDang !== id && OB.posts.videoUrl(p.videoUrl); });
      others.forEach(function (p) { posts[p.maBaiDang] = posts[p.maBaiDang] || p; });
      $('watchShop').innerHTML = others.length ? '<div class="watch-grid">' + others.map(function (p) {
        return '<button type="button" class="watch-thumb" data-open="' + Number(p.maBaiDang) + '"><img src="' + esc(thumbnail(OB.posts.videoUrl(p.videoUrl))) + '" alt="" loading="lazy"><span>' + esc(p.tieuDe) + '</span></button>';
      }).join('') + '</div>' : '<p class="text-muted text-center py-3">Cửa hàng chưa có video nào khác.</p>';
    }).catch(function (err) {
      if (request === shopSequence) { $('watchShop').innerHTML = '<p class="text-danger text-center py-3">' + esc(err.message) + '</p>'; }
    });
  }

  function syncNav() {
    $('videoPrev').disabled = !active || !active.previousElementSibling;
    $('videoNext').disabled = !active || !active.nextElementSibling;
  }

  function activate(item) {
    active = item;
    if (!reduceMotion) { play(item.querySelector('video')); }
    var id = Number(item.getAttribute('data-id'));
    if (id !== activeId) {
      activeId = id;
      drawPanel(posts[id]);
      window.history.replaceState(null, '', '/videos?bai=' + id);
    }
    var next = item.nextElementSibling;
    if (next) { next.querySelector('video').preload = 'metadata'; }
    if (!next || !next.nextElementSibling) { load(); }
    syncNav();
  }

  var watcher = new IntersectionObserver(function (entries) {
    entries.forEach(function (entry) {
      if (entry.isIntersecting) { activate(entry.target); } else { entry.target.querySelector('video').pause(); }
    });
  }, { root: feed, threshold: 0.6 });

  function slideOf(id) { return feed.querySelector('[data-id="' + id + '"]'); }

  function append(items) {
    var added = 0;
    items.forEach(function (p) {
      if (!OB.posts.videoUrl(p.videoUrl) || slideOf(p.maBaiDang)) { return; }
      posts[p.maBaiDang] = p;
      feed.insertAdjacentHTML('beforeend', slide(p));
      prepare(feed.lastElementChild);
      added++;
    });
    return added;
  }

  function load() {
    if (loading || finished) { return; }
    loading = true;
    OB.request('GET', '/api/posts?loai=VIDEO&page=' + page + '&size=' + PAGE_SIZE).then(function (data) {
      page++;
      finished = page >= data.totalPages;
      var added = append(data.content);
      var any = feed.children.length > 0;
      state(any ? '' : 'Chưa có video nào.');
      show('videoSound', any);
      syncNav();
      loading = false;
      if (!added) { load(); }
    }).catch(function (err) {
      loading = false;
      if (feed.children.length) { OB.toast(err.message, 'danger'); } else { state(err.message); }
    });
  }

  function reveal(item) { item.scrollIntoView({ behavior: reduceMotion ? 'auto' : 'smooth', block: 'nearest' }); }

  function step(delta) {
    var target = active && (delta > 0 ? active.nextElementSibling : active.previousElementSibling);
    if (target) { reveal(target); }
  }

  function toggle(video) { if (video.paused) { play(video); } else { video.pause(); } }

  function sheet(open) {
    $('watch').classList.toggle('is-open', open);
    $('watchPanel').inert = narrow.matches && !open;
  }

  feed.addEventListener('click', function (event) {
    if (event.target.tagName !== 'VIDEO') { return; }
    if ($('watch').classList.contains('is-open')) { sheet(false); } else { toggle(event.target); }
  });

  $('videoSound').addEventListener('click', function () {
    muted = !muted;
    feed.querySelectorAll('video').forEach(function (v) { v.muted = muted; });
    this.setAttribute('aria-label', muted ? 'Bật tiếng' : 'Tắt tiếng');
    this.querySelector('i').className = 'bi ' + (muted ? 'bi-volume-mute-fill' : 'bi-volume-up-fill');
  });
  $('videoPrev').addEventListener('click', function () { step(-1); });
  $('videoNext').addEventListener('click', function () { step(1); });

  $('watchClose').addEventListener('click', function (event) {
    var from = document.referrer;
    if (from.indexOf(window.location.origin + '/') === 0 && from.indexOf('/videos') < 0 && window.history.length > 1) {
      event.preventDefault();
      window.history.back();
    }
  });
  $('watchSheetClose').addEventListener('click', function () { sheet(false); });

  $('watchPanel').addEventListener('click', function (event) {
    var more = event.target.closest('.watch-more');
    if (more) {
      var short = $('watchAbout').querySelector('.watch-text').classList.toggle('is-short');
      more.textContent = short ? 'Xem thêm' : 'Thu gọn';
      more.setAttribute('aria-expanded', String(!short));
      return;
    }
    if (event.target.closest('[data-copy]')) {
      var link = linkOf(activeId);
      Promise.resolve().then(function () { return navigator.clipboard.writeText(link); }).then(function () {
        OB.toast('Đã sao chép liên kết.', 'success');
      }).catch(function () { window.prompt('Sao chép liên kết này:', link); });
      return;
    }
    var open = event.target.closest('[data-open]');
    if (open) {
      var id = Number(open.getAttribute('data-open'));
      var item = slideOf(id);
      if (!item) {
        active.insertAdjacentHTML('afterend', slide(posts[id]));
        item = active.nextElementSibling;
        prepare(item);
      }
      sheet(false);
      reveal(item);
    }
  });
  $('watchTabComments').addEventListener('click', function () { selectTab(false); });
  $('watchTabShop').addEventListener('click', function () { selectTab(true); });
  document.querySelector('.watch-tabs').addEventListener('keydown', function (event) {
    if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') { return; }
    var shop = $('watchTabShop').getAttribute('aria-selected') !== 'true';
    selectTab(shop);
    $(shop ? 'watchTabShop' : 'watchTabComments').focus();
  });

  OB.posts.onComments = function () {
    selectTab(false);
    if (narrow.matches) { sheet(true); $('watchScroll').scrollTop = document.querySelector('.watch-tabs').offsetTop; } else { comments.focus(); }
  };

  document.addEventListener('ob:post', function (event) {
    var p = posts[event.detail.maBaiDang];
    if (p) { Object.assign(p, event.detail); }
  });

  document.addEventListener('keydown', function (event) {
    var tag = event.target.tagName;
    if (event.key === 'Escape' && $('watch').classList.contains('is-open')) { sheet(false); return; }
    if (/^(INPUT|TEXTAREA|SELECT)$/.test(tag)) { return; }
    if (tag === 'VIDEO' && (event.key === ' ' || event.key === 'Enter')) {
      event.preventDefault();
      toggle(event.target);
    } else if ((event.key === 'ArrowDown' || event.key === 'ArrowUp') && !event.target.closest('.watch-panel')) {
      event.preventDefault();
      step(event.key === 'ArrowDown' ? 1 : -1);
    }
  });

  narrow.addEventListener('change', function () { sheet(false); });
  sheet(false);

  (first ? OB.request('GET', '/api/posts/' + first).then(function (p) {
    if (p.loai === 'VIDEO') { append([p]); state(''); }
  }).catch(function (err) { OB.toast(err.message, 'warning'); }) : Promise.resolve()).then(load);
})();
