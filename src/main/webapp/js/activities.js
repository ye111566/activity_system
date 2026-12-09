(function () {
    var listBox = document.getElementById('list');
    var keywordInput = document.getElementById('keyword');
    var stateFilter = document.getElementById('stateFilter');
    var all = [];
    var timer = null;

    function mineText(a) {
        if (a.myStatus === 'pending') {
            return '申请审核中';
        }
        if (a.myCheckinStatus === 'present') {
            return '已经签到';
        }
        if (a.myCheckinStatus === 'absent') {
            return '缺勤';
        }
        if (a.myStatus === 'signed') {
            return a.checkinOpen ? '可以签到了' : '已经报名';
        }
        if (a.myStatus === 'rejected') {
            return '申请被拒绝';
        }
        return '';
    }

    function card(a) {
        var state = activityState(a);
        var mine = mineText(a);
        return '<a class="card" href="activity.html?id=' + a.id + '">' +
            '<div class="card-top">' +
            '<span class="tag">' + esc(a.category) + '</span>' +
            '<span class="' + statusClass(state) + '">' + esc(state) + '</span>' +
            '</div>' +
            '<h3>' + esc(a.title) + '</h3>' +
            '<p class="meta">活动ID #' + a.id + '</p>' +
            '<p class="meta">时间 ' + formatTime(a.startTime) + ' 到 ' + formatTime(a.endTime) + '</p>' +
            '<p class="meta">地点 ' + esc(a.location) + '</p>' +
            '<p class="meta">负责老师 ' + esc(a.teacherName || '-') + '</p>' +
            '<p class="meta">' + (a.needApply ? '需要老师审核' : '可以直接报名') + '</p>' +
            '<p class="desc">' + esc(a.description || '这个活动还没有写简介') + '</p>' +
            '<div class="card-foot">' +
            '<span>已报名 ' + a.signupCount + ' / ' + a.capacity + '</span>' +
            (mine ? '<span class="mine">' + mine + '</span>' : '') +
            '</div>' +
            '<div class="card-hint">点击查看详情 &gt;</div>' +
            '</a>';
    }

    function render() {
        var mode = stateFilter.value;
        var list = all.filter(function (a) {
            if (mode === 'open') {
                return a.phase === 'signup';
            }
            if (mode === 'ongoing') {
                return a.phase === 'ongoing';
            }
            if (mode === 'signed') {
                return a.myStatus === 'signed' || a.myStatus === 'pending';
            }
            if (mode === 'ended') {
                return a.phase === 'ended';
            }
            return true;
        });
        if (list.length === 0) {
            listBox.innerHTML = '<div class="empty">没有符合条件的活动</div>';
            return;
        }
        listBox.innerHTML = list.map(card).join('');
    }

    async function load() {
        var url = 'api/activities?keyword=' + encodeURIComponent(keywordInput.value.trim());
        var result = await apiGet(url);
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

    initPage('student').then(function (user) {
        if (user) {
            load();
        }
    });

    keywordInput.addEventListener('input', function () {
        clearTimeout(timer);
        timer = setTimeout(load, 350);
    });

    stateFilter.addEventListener('change', render);
})();
