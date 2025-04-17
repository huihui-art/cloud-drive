-- 定义输出文件路径
local result_file = "wrk_429_results.txt"

-- 在脚本开始时清空文件
local init_file = io.open(result_file, "w")
if init_file then 
    init_file:write("")
    init_file:close()
end

-- 创建一个标志文件，标记该线程是否已开始记录
local thread_flag_file = "thread_started.flag"
local flag = io.open(thread_flag_file, "w")
if flag then flag:close() end

-- 每次请求完成时执行
response = function(status, headers, body)
    -- 解析JSON响应中的code字段
    local code = body:match('"code":%s*(%d+)')
    code = tonumber(code) or 0
    
    -- 将结果附加到文件中
    local f = io.open(result_file, "a")
    if f then
        f:write(tostring(code), "\n")
        f:close()
    end
    
    -- 打印几个响应样本
    print(string.format("Response: HTTP %d, JSON code %d", status, code))
end

-- 压测结束后打印结果
done = function(summary, latency, requests)
    -- 读取文件中的结果
    local codes = {}
    local total_codes = 0
    
    local f = io.open(result_file, "r")
    if f then
        for line in f:lines() do
            local code = tonumber(line)
            if code then
                codes[code] = (codes[code] or 0) + 1
                total_codes = total_codes + 1
            end
        end
        f:close()
    end
    
    -- 打印总请求数和状态码统计
    io.write("=== Summary ===\n")
    io.write(string.format("Total requests: %d\n", summary.requests))
    io.write(string.format("Total bytes: %d\n", summary.bytes))
    io.write(string.format("Duration: %.2fms\n", summary.duration / 1000))
    io.write(string.format("Requests/sec: %.2f\n", summary.requests / (summary.duration / 1000000)))
    
    io.write("\n=== JSON Code Analysis ===\n")
    io.write(string.format("Responses captured: %d\n", total_codes))
    
    if total_codes > 0 then
        -- 输出每种代码的数量和百分比
        for code, count in pairs(codes) do
            local percent = (count / total_codes) * 100
            io.write(string.format("JSON code %d: %d (%.2f%%)\n", code, count, percent))
        end
        
        -- 特别关注429
        if codes[429] then
            local percent_429 = (codes[429] / total_codes) * 100
            
            io.write(string.format("\nJSON code 429 details:\n"))
            io.write(string.format("Count: %d out of %d captured (%.2f%%)\n", 
                                 codes[429], total_codes, percent_429))
            
            -- 估计总体429比例
            local estimated_429 = math.floor(summary.requests * (codes[429] / total_codes) + 0.5)
            io.write(string.format("Estimated total 429 responses: %d\n", estimated_429))
        else
            io.write("\nNo JSON code 429 responses detected\n")
        end
    else
        io.write("No data captured for analysis\n")
    end
    
    -- 提示文件保存位置
    io.write(string.format("\nRaw data saved to: %s\n", result_file))
    io.write(string.format("Capture rate: %.1f%% of total requests\n", 
                         (total_codes/summary.requests)*100))
    
    -- 可选：清理文件
    -- os.remove(result_file)
    -- os.remove(thread_flag_file)
end