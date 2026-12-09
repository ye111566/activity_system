(function () {
    var listBox = document.getElementById('messageList');
    var countBox = document.getElementById('messageCount');
    var categoryFilter = document.getElementById('categoryFilter');
    var sortFilter = document.getElementById('sortFilter');
    var keywordInput = document.getElementById('keyword');
    var all = [];
    var timer = null;

    function categoryText(category) {
        return category === 'prepare' ? '活动准备' : '活动签到';
    }

    function itemHtml(n) {
        var link = n.activityId
            ? '<div class="message-foot"><a href="activity.html?id=' + n.activityId + '">查看活动 #'
                + n.activityId + '</a></div>'
            : '';
        return '<article class="message-item">' +
            '<div class="message-top">' +
            '<span class="badge ' + (n.category === 'prepare' ? 'prepare' : 'checkin') + '">' +
            categoryText(n.category) + '</span>' +
            '<span class="message-time">' + formatTime(n.createdTime) + '</span>' +
            '</div>' +
            '<h3>' + esc(n.title) + '</h3>' +
            '<p>' + esc(n.content) + '</p>' +
            link +
            '</article>';
    }

    function render() {
        var category = categoryFilter.value;
        var keyword = keywordInput.value.trim().toLowerCase();
        var factor = sortFilter.value === 'desc' ? -1 : 1;
        var list = all.filter(function (n) {
            if (category !== 'all' && n.category !== category) {
                return false;
            }
            if (!keyword) {
                return true;
            }
            var text = ((n.title || '') + ' ' + (n.content || '') + ' '
                + (n.activityTitle || '')).toLowerCase();
            return text.indexOf(keyword) >= 0;
        });
        list.sort(function (a, b) {
            var diff = parseTime(a.createdTime) - parseTime(b.createdTime);
            if (diff !== 0) {
                return factor * diff;
            }
            return factor * (a.id - b.id);
        });

        countBox.textContent = '共 ' + list.length + ' 条消息';
        if (list.length === 0) {
            listBox.innerHTML = '<div class="empty">没有符合条件的消息</div>';
            return;
        }
        listBox.innerHTML = list.map(itemHtml).join('');
    }

    async function load() {
        var result = await apiGet('api/notifications');
        if (result.status === 401 || result.status === 403) {
            location.replace('index.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            listBox.innerHTML = '<div class="empty">' + esc(result.body.message || '加载失败') + '</div>';
            return;
        }
        all = result.body.data || [];
        render();
    }

    categoryFilter.addEventListener('change', render);
    sortFilter.addEventListener('change', render);
    keywordInput.addEventListener('input', function () {
        clearTimeout(timer);
        timer = setTimeout(render, 250);
    });

    initPage('student').then(function (user) {
        if (user) {
            load();
        }
    });
})();
