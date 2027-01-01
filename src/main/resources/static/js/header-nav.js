(function () {
  'use strict';

  var OB = window.BookLoop;
  var list = document.querySelector('[data-category-list]');

  function markNav() {
    var path = window.location.pathname;
    var tab = new URLSearchParams(window.location.search).get('tab');
    var here = path === '/' && tab ? '/?tab=' + tab : path;
    document.querySelectorAll('[data-nav]').forEach(function (link) {
      if (link.getAttribute('data-nav') !== here && link.getAttribute('data-nav-also') !== here) { return; }
      link.classList.add('active');
      link.setAttribute('aria-current', 'page');
      var bar = link.closest('.main-nav-links');
      if (bar) { bar.scrollLeft = link.offsetLeft - (bar.clientWidth - link.offsetWidth) / 2; }
    });
  }

  markNav();
  window.addEventListener('load', markNav);
  if (!OB || !list) { return; }

  var CACHE_KEY = 'bookloop_categories';

  function readCache() {
    try {
      var names = JSON.parse(window.sessionStorage.getItem(CACHE_KEY));
      return Array.isArray(names) ? names : null;
    } catch (e) {
      return null;
    }
  }

  function writeCache(names) {
    try { window.sessionStorage.setItem(CACHE_KEY, JSON.stringify(names)); } catch (e) { }
  }

  function currentCategory() {
    var path = window.location.pathname;
    if (path !== '/' && path !== '/books') { return null; }

    var params = new URLSearchParams(window.location.search);
    var category = (params.get('category') || '').trim();
    if (category) { return category; }

    return path === '/books' && !params.get('q') ? '' : null;
  }

  function markActive() {
    var current = currentCategory();
    list.querySelectorAll('[data-category]').forEach(function (link) {
      var active = current !== null && link.getAttribute('data-category') === current;
      link.classList.toggle('active', active);
      if (active) { link.setAttribute('aria-current', 'page'); } else { link.removeAttribute('aria-current'); }
    });
    var button = list.parentNode.querySelector('.main-nav-cats');
    if (button) { button.classList.toggle('active', current !== null); }
  }

  function chip(name) {
    var item = document.createElement('li');
    var link = document.createElement('a');
    link.className = 'dropdown-item';
    link.setAttribute('href', '/books?category=' + encodeURIComponent(name));
    link.setAttribute('data-category', name);
    link.textContent = name;
    item.appendChild(link);
    return item;
  }

  function render(names) {
    if (!names.length) { return; }
    while (list.children.length > 1) {
      list.removeChild(list.children[list.children.length - 1]);
    }
    names.forEach(function (name) { list.appendChild(chip(name)); });
    markActive();
  }

  markActive();

  var cached = readCache();
  if (cached) {
    render(cached);
    return;
  }

  OB.request('GET', '/api/books/categories', undefined, { token: null }).then(function (categories) {
    var names = (categories || [])
      .map(function (category) { return (category.tenDanhMuc || '').trim(); })
      .filter(function (name) { return !!name; });
    writeCache(names);
    render(names);
  }, function () { });
})();
