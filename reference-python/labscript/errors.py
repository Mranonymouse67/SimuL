class MError(Exception):
    def __init__(s, msg, fn=None, id=''):
        super().__init__(msg); s.msg, s.fn, s.id, s.trace = msg, fn, id, []
    def text(s):
        t = '??? ' + (f'Error using ==> {s.fn}\n' if s.fn else '') + s.msg
        return t + ''.join('\n' + x for x in s.trace)

class MSyntax(MError):
    def __init__(s, msg, src='', col=0):
        super().__init__(msg); s.src, s.col = src, col
    def text(s):
        return f'??? {s.src}\n{" " * (s.col + 4)}|\nError: {s.msg}'
