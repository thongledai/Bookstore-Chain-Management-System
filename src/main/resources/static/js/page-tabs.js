(function () {
  'use strict';

  document.querySelectorAll('.page-tabs').forEach(function (bar) {
    var tabs = Array.prototype.slice.call(bar.querySelectorAll('[role="tab"]'));

    function select(tab, remember) {
      tabs.forEach(function (t) {
        var on = t === tab;
        t.setAttribute('aria-selected', String(on));
        t.tabIndex = on ? 0 : -1;
      });
      tabs.forEach(function (t) {
        var panel = document.getElementById(t.getAttribute('data-tab'));
        if (panel) { panel.classList.toggle('d-none', panel.id !== tab.getAttribute('data-tab')); }
      });
      if (remember) {
        var hash = tab.getAttribute('data-hash');
        window.history.replaceState(null, '', window.location.pathname + window.location.search + (hash ? '#' + hash : ''));
      }
      bar.dispatchEvent(new window.CustomEvent('tabchange', { detail: tab }));
    }

    bar.addEventListener('click', function (event) {
      var tab = event.target.closest('[role="tab"]');
      if (tab && tab.getAttribute('aria-selected') !== 'true') { select(tab, true); }
    });
    bar.addEventListener('keydown', function (event) {
      var step = event.key === 'ArrowRight' ? 1 : event.key === 'ArrowLeft' ? -1 : 0;
      var index = tabs.indexOf(event.target.closest('[role="tab"]'));
      if (!step || index < 0) { return; }
      var next = tabs[(index + step + tabs.length) % tabs.length];
      next.focus();
      select(next, true);
    });

    var hash = window.location.hash.slice(1);
    var first = hash && tabs.find(function (t) { return t.getAttribute('data-hash') === hash; });
    if (first) { select(first, false); }
  });
})();
