//公共方法,每个页面都引这个文件
var currentUser = null;

async function request(url, options) {
    var config = Object.assign({ credentials: 'same-origin', cache: 'no-store' }, options || {});
    var response;
    try {
        response = await fetch(url, config);
    } catch (e) {
        return { status: 0, body: { code: 'NETWORK', message: '网络连接失败' } };
    }
    var body = null;
    try {
        body = await response.json();
    } catch (e) {
        body = { code: 'BAD_RESPONSE', message: '服务器返回的数据格式不对' };
    }
    return { status: response.status, body: body };
}

function apiGet(url) {
    return request(url, { method: 'GET' });
}

function apiPost(url, data) {
    return request(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' },
        body: new URLSearchParams(data || {}).toString()
    });
}

function esc(value) {
    return String(value == null ? '' : value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}

function toast(message, error) {
    var box = document.getElementById('toast');
    if (!box) {
        box = document.createElement('div');
        box.id = 'toast';
        box.className = 'toast';
        document.body.appendChild(box);
    }
    box.textContent = message;
    box.className = 'toast show' + (error ? ' error' : '');
    clearTimeout(box.timer);
    box.timer = setTimeout(function () {
        box.className = 'toast';
    }, 2500);
}

//进页面先查当前登录的人,没登录就回登录页
async function initPage(needAdmin) {
    var result = await apiGet('api/me');
    if (result.status === 401) {
        location.replace('index.html');
        return null;
    }
    if (result.body.code !== 'SUCCESS') {
        toast(result.body.message || '获取登录信息失败', true);
        return null;
    }
    currentUser = result.body.data;
    var nameBox = document.getElementById('userName');
    if (nameBox) {
        nameBox.textContent = currentUser.realName;
    }
    if (currentUser.role === 'admin') {
        var adminLink = document.querySelector('.admin-only');
        if (adminLink) {
            adminLink.hidden = false;
        }
    }
    if (needAdmin && currentUser.role !== 'admin') {
        location.replace('activities.html');
        return null;
    }
    return currentUser;
}

function markNav(name) {
    var link = document.querySelector('.nav a[data-nav="' + name + '"]');
    if (link) {
        link.classList.add('active');
    }
}

function bindLogout() {
    var btn = document.getElementById('logoutBtn');
    if (!btn) {
        return;
    }
    btn.addEventListener('click', async function () {
        await apiPost('api/logout');
        location.replace('index.html');
    });
}

function formatTime(text) {
    return text ? String(text).replace('T', ' ') : '-';
}

//后台返回的时间中间是空格,直接newDate有些浏览器不认
function parseTime(text) {
    return text ? new Date(String(text).replace(' ', 'T')) : null;
}

//转成datetime-local能用的格式
function toInputTime(text) {
    return text ? String(text).replace(' ', 'T') : '';
}

function statusClass(text) {
    if (text === '报名中' || text === '已报名' || text === '已签到') {
        return 'badge open';
    }
    if (text === '名额已满' || text === '报名已截止' || text === '报名未开始') {
        return 'badge full';
    }
    if (text === '已取消' || text === '活动已取消') {
        return 'badge cancel';
    }
    return 'badge';
}

function activityState(a) {
    if (a.status === 'cancelled') {
        return '已取消';
    }
    if (a.myCheckinTime) {
        return '已签到';
    }
    if (a.ended) {
        return '已结束';
    }
    if (a.myStatus === 'signed') {
        return '已报名';
    }
    if (a.signupOpen) {
        return '报名中';
    }
    if (a.signupCount >= a.capacity) {
        return '名额已满';
    }
    if (parseTime(a.signStart) > new Date()) {
        return '报名未开始';
    }
    return '报名已截止';
}

document.addEventListener('DOMContentLoaded', function () {
    bindLogout();
    markNav(document.body.getAttribute('data-nav') || '');
});
